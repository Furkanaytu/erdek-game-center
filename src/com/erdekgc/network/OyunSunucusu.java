package com.erdekgc.network;

import com.erdekgc.model.*;
import com.erdekgc.model.enums.Rol;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.repository.DuyuruDepo;
import com.erdekgc.repository.LobiDepo;
import com.erdekgc.repository.SohbetOdasiDepo;
import com.erdekgc.service.*;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

// ---- BU SINIFI YAPAY ZEKA DESTEGI KULLANARAK YAZDIK. ----

// Tüm istemcilerin bağlandığı merkezi TCP sunucu sınıfı
public class OyunSunucusu {
    private final int port;
    // Birden fazla thread aynı anda ekleme/silme yapacağı için thread-safe liste kullandık
    private final List<IstemciBaglantisi> bagliIstemciler = new CopyOnWriteArrayList<>();
    private final SohbetServisi sohbetServisi;
    private final LobiServisi lobiServisi;
    private final KullaniciServisi kullaniciServisi;
    private final MasaServisi masaServisi;
    private final SiparisServisi siparisServisi;
    private TurnuvaServisi turnuvaServisi;
    private DuyuruDepo duyuruDepo;
    private volatile boolean calisiyor; // Durdurma sinyali tüm thread'lerce hemen görülsün diye
    private ServerSocket serverSocket;

    // --- KURULUM (CONSTRUCTORS) ---

    // Sadece port verilince varsayılan depolarla hızlıca ayağa kalkmak için
    public OyunSunucusu(int port) {
        this(port, new SohbetOdasiDepo(), new LobiDepo());
    }

    private OyunSunucusu(int port, SohbetOdasiDepo sohbetDepo, LobiDepo lobiDepo) {
        this(port, new SohbetServisi(sohbetDepo, lobiDepo), new LobiServisi(lobiDepo), null, null, null);
    }

    public OyunSunucusu(int port, SohbetServisi sohbetServisi, LobiServisi lobiServisi) {
        this(port, sohbetServisi, lobiServisi, null, null, null);
    }

    // Tüm servislerin dışarıdan verildiği asıl constructor
    public OyunSunucusu(int port,
                        SohbetServisi sohbetServisi,
                        LobiServisi lobiServisi,
                        KullaniciServisi kullaniciServisi,
                        MasaServisi masaServisi,
                        SiparisServisi siparisServisi) {
        this.port = port;
        this.sohbetServisi = Objects.requireNonNull(sohbetServisi, "SohbetServisi null olamaz.");
        this.lobiServisi = Objects.requireNonNull(lobiServisi, "LobiServisi null olamaz.");
        this.kullaniciServisi = kullaniciServisi;
        this.masaServisi = masaServisi;
        this.siparisServisi = siparisServisi;
    }

    // --- GETTER & SETTER ---

    public SohbetServisi getSohbetServisi() {
        return sohbetServisi;
    }

    public LobiServisi getLobiServisi() {
        return lobiServisi;
    }

    public KullaniciServisi getKullaniciServisi() {
        return kullaniciServisi;
    }

    public MasaServisi getMasaServisi() {
        return masaServisi;
    }

    public SiparisServisi getSiparisServisi() {
        return siparisServisi;
    }

    public TurnuvaServisi getTurnuvaServisi() {
        return turnuvaServisi;
    }

    public void setTurnuvaServisi(TurnuvaServisi turnuvaServisi) {
        this.turnuvaServisi = turnuvaServisi;
    }

    public void setDuyuruDepo(DuyuruDepo duyuruDepo) {
        this.duyuruDepo = duyuruDepo;
    }

    // --- SUNUCU YASAM DONGUSU & BAGLANTI YONETIMI ---

    // Belirlenen portta ServerSocket açıp gelen her istemciyi ayrı thread'e atar
    public void baslat() throws IOException {
        serverSocket = new ServerSocket(port);
        calisiyor = true;
        System.out.println("Erdek Game Center sunucusu " + port + " portunda baslatildi.");

        while (calisiyor) {
            try {
                // Yeni bir istemci bağlanana kadar burada bekler
                Socket istemciSoketi = serverSocket.accept();
                IstemciBaglantisi baglanti = new IstemciBaglantisi(istemciSoketi, this);
                Thread thread = new Thread(baglanti);
                thread.setDaemon(true); // Sunucu kapanınca arkada asılı kalmasın
                thread.start();
            } catch (IOException e) {
                if (calisiyor) {
                    System.out.println("Istemci kabul edilirken hata: " + e.getMessage());
                }
            }
        }
    }

    public void durdur() {
        calisiyor = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
    }

    void istemciEklendi(IstemciBaglantisi baglanti) {
        bagliIstemciler.add(baglanti);
    }

    // İstemci çıktığında listeden siler ve eğer bir lobideyse otomatik çıkarıp odaya haber verir
    void istemciCikarildi(IstemciBaglantisi baglanti) {
        bagliIstemciler.remove(baglanti);
        String kullanici = baglanti.getKullaniciAdi();
        if (kullanici == null || kullanici.isBlank()) {
            return;
        }
        String aranan = kullanici.trim();
        // Kullanıcının üye olduğu lobi varsa orada hayalet gibi kalmasın diye hepsini tarıyoruz
        for (Lobi lobi : lobiServisi.tumLobileriListele()) {
            Optional<String> lobidekiEslesme = lobi.getOyuncular().stream()
                    .filter(oyuncu -> oyuncu != null && oyuncu.equalsIgnoreCase(aranan))
                    .findFirst();
            if (lobidekiEslesme.isPresent()) {
                MesajPaketi ayrilmaBilgisi = lobiServisi.lobidenAyril(lobidekiEslesme.get(), lobi.getId());
                if (ayrilmaBilgisi.getKomut() == KomutTipi.BASARILI) {
                    lobiyeYayinla(lobi.getId(), ayrilmaBilgisi);
                }
            }
        }
    }

    // Paketi o an bağlı olan tüm istemcilere gönderir (genel sohbet vb.)
    public void herkeseYayinla(MesajPaketi paket) {
        for (IstemciBaglantisi istemci : bagliIstemciler) {
            istemci.mesajGonder(paket);
        }
    }

    // Paketi sadece belirtilen lobideki çevrimiçi oyunculara yollar
    public void lobiyeYayinla(String lobiId, MesajPaketi paket) {
        Optional<Lobi> lobiOpt = lobiServisi.lobiBul(lobiId);
        if (lobiOpt.isEmpty()) {
            return;
        }
        Set<String> uyeler = lobiOpt.get().getOyuncular();
        // Bağlı istemcileri gezip sadece lobide adı geçenlere mesajı atıyoruz
        for (IstemciBaglantisi istemci : bagliIstemciler) {
            String bagliKullanici = istemci.getKullaniciAdi();
            if (bagliKullanici != null && uyeler.stream().anyMatch(u -> u.equalsIgnoreCase(bagliKullanici.trim()))) {
                istemci.mesajGonder(paket);
            }
        }
    }

    // --- PAKET YONLENDIRME (ROUTER) ---

    // İstemciden gelen paketin komut tipine göre ilgili metoda yönlendirme yapar
    public void paketAlindi(IstemciBaglantisi kaynak, MesajPaketi paket) {
        switch (paket.getKomut()) {
            // GIRIS & KAYIT
            case GIRIS -> girisIsle(kaynak, paket);
            case KAYIT_OL -> kayitOlIsle(kaynak, paket);

            // LOBI & SOHBET
            case LOBI_LISTELE -> lobiListeleIsle(kaynak);
            case LOBI_OLUSTUR -> lobiOlusturIsle(kaynak, paket);
            case LOBI_KATIL -> lobiKatilIsle(kaynak, paket);
            case LOBI_DAVET_GONDER -> lobiDavetGonderIsle(kaynak, paket);
            case LOBI_AYRIL -> lobiAyrilIsle(kaynak, paket);
            case SOHBET_GONDER -> sohbetIsle(kaynak, paket);

            // MASA ISLEMLERI
            case MASA_LISTELE -> masaListeleIsle(kaynak);
            case MASA_AC -> masaAcIsle(kaynak, paket);
            case MASA_KAPAT -> masaKapatIsle(kaynak, paket);
            case MASA_EKLE -> masaEkleIsle(kaynak, paket);

            // KAFE & SIPARIS
            case URUN_LISTELE -> urunListeleIsle(kaynak);
            case SIPARIS_VER -> siparisVerIsle(kaynak, paket);
            case SIPARISLERIM -> siparislerimIsle(kaynak);

            // BAKIYE & PROFIL
            case BAKIYE_GOR -> bakiyeGorIsle(kaynak);
            case BAKIYE_YUKLE -> bakiyeYukleIsle(kaynak, paket);
            case PROFIL_GUNCELLE -> profilGuncelleIsle(kaynak, paket);
            case UYELIK_GUNCELLE -> uyelikGuncelleIsle(kaynak, paket);

            // TURNUVA, RANK & DUYURU
            case TURNUVA_LISTELE -> turnuvaListeleIsle(kaynak);
            case TURNUVA_KATIL -> turnuvaKatilIsle(kaynak, paket);
            case RANK_LISTELE -> rankListeleIsle(kaynak);
            case DUYURU_LISTELE -> duyuruListeleIsle(kaynak);

            // ADMIN ISLEMLERI
            case SIPARIS_LISTELE -> siparisListeleAdminIsle(kaynak);
            case SIPARIS_DURUM_GUNCELLE -> siparisDurumGuncelleIsle(kaynak, paket);
            case STOK_GUNCELLE -> stokGuncelleIsle(kaynak, paket);
            case TURNUVA_OLUSTUR -> turnuvaOlusturIsle(kaynak, paket);
            case TURNUVA_DURUM_GUNCELLE -> turnuvaDurumGuncelleIsle(kaynak, paket);
            case RANK_PUAN_GUNCELLE -> rankPuanGuncelleIsle(kaynak, paket);
            case DUYURU_EKLE -> duyuruEkleIsle(kaynak, paket);
            case DUYURU_SIL -> duyuruSilIsle(kaynak, paket);
            case RAPOR_GOR -> raporGorIsle(kaynak);

            default -> kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Desteklenmeyen komut: " + paket.getKomut()));
        }
    }

    // --- GIRIS & KAYIT ---

    private void girisIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        String kullaniciAdi = paket.getGonderen() == null ? "" : paket.getGonderen().trim();
        String sifre = paket.getIcerik() == null ? "" : paket.getIcerik().trim();

        // Kullanıcı servisi bağlı değilse (örneğin sadece sohbet testi yapılıyorsa) direkt kabul et
        if (kullaniciServisi == null) {
            kaynak.setKullaniciAdi(kullaniciAdi);
            kaynak.setGirisYapildi(true);
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), "Baglanti basarili"));
            return;
        }

        if (!kullaniciServisi.girisDogrula(kullaniciAdi, sifre)) {
            kaynak.setGirisYapildi(false);
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kullaniciAdi, "Kullanici adi veya sifre hatali."));
            return;
        }

        // Giriş başarılıysa rol bilgisini ve kullanıcı adını bağlantıya kaydediyoruz
        kullaniciServisi.adaGoreBul(kullaniciAdi).ifPresent(k -> {
            kaynak.setKullaniciAdi(k.getKullaniciAdi());
            kaynak.setRol(k.getRol());
            kaynak.setGirisYapildi(true);
        });

        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.BASARILI,
                "SUNUCU",
                kaynak.getKullaniciAdi(),
                "Giris basarili (" + kaynak.getRol() + ")"));
    }

    // Yeni üye kaydını işler. Format: hedef = kullaniciAdi, icerik = "sifre;bakiye;adSoyad;telNo"
    private void kayitOlIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (kullaniciServisi == null) {
            return;
        }
        // Giriş yapılmışsa yeni kayıt ekleme yetkisini sadece admine veriyoruz
        if (kaynak.getRol() != null && kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Giris yaptiktan sonra sadece ADMIN yeni uye kaydi olusturabilir."));
            return;
        }

        String yeniKullaniciAdi = paket.getHedef() == null ? "" : paket.getHedef().trim();
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik().trim();
        // -1 veriyoruz ki sondaki boş alanlar split sırasında kaybolmasın
        String[] parcalar = icerik.split(";", -1);

        if (yeniKullaniciAdi.isEmpty() || parcalar.length < 2) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Format: kullaniciAdi, icerik=sifre;bakiye;adSoyad;telNo"));
            return;
        }

        try {
            String sifre = parcalar[0].trim();
            double bakiye = parcalar[1].trim().isEmpty() ? 0.0 : Double.parseDouble(parcalar[1].trim());
            String adSoyad = parcalar.length >= 3 ? parcalar[2].trim() : "";
            String telNo = parcalar.length >= 4 ? parcalar[3].trim() : "";

            // Çakışmaması için milisaniye bazlı basit bir ID üretiyoruz
            String id = "K-" + System.currentTimeMillis();
            Uye yeniUye = new Uye(id, yeniKullaniciAdi, sifre, UyelikTipi.ECO, bakiye);
            yeniUye.setAdSoyad(adSoyad);
            yeniUye.setTelNo(telNo);

            kullaniciServisi.kaydet(yeniUye);

            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Kayit basarili: " + yeniKullaniciAdi
                            + (adSoyad.isEmpty() ? "" : " (" + adSoyad + ")")
                            + " | Bakiye: " + bakiye + " TL"));
        } catch (NumberFormatException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Bakiye sayisal bir deger olmalidir."));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // --- LOBI & SOHBET ---

    private void lobiListeleIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String alici = kaynak.getKullaniciAdi();
        List<Lobi> acikLobiler = lobiServisi.acikLobileriListele();

        if (acikLobiler.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.LOBI_LISTELE, "SUNUCU", alici, "Aktif acik lobi bulunmuyor."));
            return;
        }

        // Konsola tek satırda düzgün basılabilsin diye lobileri " ; " ile birleştiriyoruz
        String ozet = acikLobiler.stream()
                .map(l -> "[" + l.getId() + "] " + l.toString() + " - Kurucu: " + l.getKurucuId())
                .collect(Collectors.joining(" ; "));

        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.LOBI_LISTELE, "SUNUCU", alici, ozet));
    }

    // Yeni lobi açma isteğini doğrular (boş ID, aynı ID, kapasite sayısı) ve lobiyi oluşturur
    private void lobiOlusturIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String kurucu = kaynak.getKullaniciAdi();
        String lobiId = paket.getHedef() == null ? "" : paket.getHedef().trim();
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik().trim();

        if (lobiId.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Lobi ID bos olamaz."));
            return;
        }
        if (lobiServisi.lobiBul(lobiId).isPresent()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Bu ID ile zaten bir lobi var: " + lobiId));
            return;
        }

        String[] parcalar = icerik.split(";", 3);
        if (parcalar.length < 3 || parcalar[0].isBlank() || parcalar[1].isBlank()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Gecersiz lobi bilgisi. Format: lobiAdi;oyunAdi;maxOyuncu"));
            return;
        }

        int maxOyuncu;
        try {
            maxOyuncu = Integer.parseInt(parcalar[2].trim());
        } catch (NumberFormatException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Kapasite gecerli bir sayi olmalidir."));
            return;
        }

        try {
            Lobi olusturulan = lobiServisi.lobiOlustur(
                    lobiId, parcalar[0].trim(), parcalar[1].trim(), kurucu, maxOyuncu);
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI,
                    kurucu,
                    olusturulan.getId(),
                    "Lobi olusturuldu: " + olusturulan));
        } catch (IllegalArgumentException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, e.getMessage()));
        }
    }

    private void lobiKatilIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String lobiId = paket.getHedef() == null ? "" : paket.getHedef().trim();
        MesajPaketi yanit = lobiServisi.lobiyeKatil(kaynak.getKullaniciAdi(), lobiId);
        // Başarılıysa lobideki herkese haber ver, değilse sadece isteği atana hata dön
        if (yanit.getKomut() == KomutTipi.BASARILI) {
            lobiyeYayinla(lobiId, yanit);
        } else {
            kaynak.mesajGonder(yanit);
        }
    }

    // Çevrimiçi olan bir oyuncuya lobi daveti yollar. hedef = kullaniciAdi, icerik = lobiId
    private void lobiDavetGonderIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String hedefKullanici = paket.getHedef() == null ? "" : paket.getHedef().trim();
        String lobiId = paket.getIcerik() == null ? "" : paket.getIcerik().trim();

        if (hedefKullanici.isEmpty() || lobiId.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Format: hedef=kullaniciAdi, icerik=lobiId"));
            return;
        }
        if (hedefKullanici.equalsIgnoreCase(kaynak.getKullaniciAdi())) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Kendinize davet gonderemezsiniz."));
            return;
        }

        // Bağlı istemciler arasından davet edilecek kişiyi buluyoruz
        IstemciBaglantisi hedefIstemci = null;
        for (IstemciBaglantisi b : bagliIstemciler) {
            if (b.getKullaniciAdi() != null
                    && b.getKullaniciAdi().equalsIgnoreCase(hedefKullanici)) {
                hedefIstemci = b;
                break;
            }
        }
        if (hedefIstemci == null) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Kullanici su an cevrimici degil: " + hedefKullanici));
            return;
        }

        // Daveti doğrudan hedef kullanıcının soketine itiyoruz
        hedefIstemci.mesajGonder(new MesajPaketi(
                KomutTipi.LOBI_DAVET_GONDER,
                kaynak.getKullaniciAdi(),
                hedefKullanici,
                lobiId));

        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.BASARILI,
                "SUNUCU",
                kaynak.getKullaniciAdi(),
                hedefKullanici + " kullanicisina #" + lobiId + " lobisi icin davet gonderildi."));
    }

    private void lobiAyrilIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String lobiId = paket.getHedef() == null ? "" : paket.getHedef().trim();
        MesajPaketi yanit = lobiServisi.lobidenAyril(kaynak.getKullaniciAdi(), lobiId);
        kaynak.mesajGonder(yanit);
        if (yanit.getKomut() == KomutTipi.BASARILI) {
            lobiyeYayinla(lobiId, yanit);
        }
    }

    // Mesajı genel sohbetse herkese, lobi mesajıysa sadece o lobidekilere dağıtır
    private void sohbetIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String gonderen = kaynak.getKullaniciAdi();
        String hedefOda = (paket.getHedef() == null || paket.getHedef().isBlank())
                ? SohbetServisi.VARSAYILAN_GENEL_ODA_ID
                : paket.getHedef().trim();

        // Lobi dışındaki birinin o lobiye mesaj atmasını engelliyoruz
        if (!SohbetServisi.VARSAYILAN_GENEL_ODA_ID.equalsIgnoreCase(hedefOda)) {
            Optional<Lobi> lobiOpt = lobiServisi.lobiBul(hedefOda);
            boolean lobideMi = lobiOpt.isPresent() && lobiOpt.get().getOyuncular().stream()
                    .anyMatch(oyuncu -> oyuncu != null && gonderen != null && oyuncu.equalsIgnoreCase(gonderen.trim()));
            if (lobiOpt.isPresent() && !lobideMi) {
                kaynak.mesajGonder(new MesajPaketi(
                        KomutTipi.HATA, "SUNUCU", gonderen, "Bu lobiye uye olmadan mesaj gonderemezsiniz."));
                return;
            }
        }

        MesajPaketi dogrulanmisPaket = new MesajPaketi(
                KomutTipi.SOHBET_GONDER, gonderen, hedefOda, paket.getIcerik());
        MesajPaketi sonuc = sohbetServisi.mesajIsle(dogrulanmisPaket);

        String hedefSonuc = sonuc.getHedef();
        if (sonuc.getKomut() == KomutTipi.HATA) {
            kaynak.mesajGonder(sonuc);
        } else if (SohbetServisi.VARSAYILAN_GENEL_ODA_ID.equalsIgnoreCase(hedefSonuc)) {
            herkeseYayinla(sonuc);
        } else {
            // Sohbet servisi oda adını "sohbet-<lobiId>" diye döndürebildiği için prefix'i temizliyoruz
            String yayinLobiId = hedefSonuc.startsWith("sohbet-")
                    ? hedefSonuc.substring("sohbet-".length())
                    : hedefSonuc;
            lobiyeYayinla(yayinLobiId, sonuc);
        }
    }

    // --- MASA ISLEMLERI ---

    private void masaListeleIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (masaServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Masa servisi aktif degil."));
            return;
        }
        String ozet = masaServisi.tumMasalariListele().stream()
                .map(b -> "#" + b.getMasaNo() + " [" + b.getDurum() + "] " + b.donanimOzeti() + " (" + b.getSaatlikUcret() + " TL/saat)")
                .collect(Collectors.joining(" ; "));
        kaynak.mesajGonder(new MesajPaketi(KomutTipi.MASA_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(),
                ozet.isEmpty() ? "Kayitli masa yok." : ozet));
    }

    private void masaAcIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (masaServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Masa servisi aktif degil."));
            return;
        }
        if (paket.getHedef() == null || paket.getHedef().isBlank()) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Masa numarasi bos olamaz."));
            return;
        }
        try {
            int masaNo = Integer.parseInt(paket.getHedef().trim());
            String sonuc = masaServisi.masaAc(masaNo, kaynak.getKullaniciAdi());
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), sonuc));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // Format: hedef = "masaNo:dakika". Masayı kapatıp ücreti üye bakiyesinden düşürür
    private void masaKapatIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (masaServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Masa servisi aktif degil."));
            return;
        }
        if (paket.getHedef() == null || !paket.getHedef().contains(":")) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Format: masaNo:dakika"));
            return;
        }
        try {
            String[] parcalar = paket.getHedef().split(":", 2);
            int masaNo = Integer.parseInt(parcalar[0].trim());
            int dakika = Integer.parseInt(parcalar[1].trim());
            String sonuc = masaServisi.masaKapatVeTahsilEt(masaNo, dakika);
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), sonuc));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // Admin yeni VIP veya Standart masa ekler. Format: icerik = "VIP/ECO;saatlikUcret;ekranKarti;monitorHz;ozelOda"
    private void masaEkleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || masaServisi == null) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }

        String masaNoStr = paket.getHedef() == null ? "" : paket.getHedef().trim();
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik().trim();
        String[] parcalar = icerik.split(";", -1);

        if (masaNoStr.isEmpty() || parcalar.length < 4) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Format: hedef=masaNo, icerik=VIP/ECO;saatlikUcret;ekranKarti;monitorHz;ozelOda"));
            return;
        }

        try {
            int masaNo = Integer.parseInt(masaNoStr);
            String tip = parcalar[0].trim().toUpperCase();
            double saatlikUcret = Double.parseDouble(parcalar[1].trim());
            String ekranKarti = parcalar[2].trim();
            int monitorHz = Integer.parseInt(parcalar[3].trim());
            boolean ozelOda = parcalar.length >= 5 && Boolean.parseBoolean(parcalar[4].trim());

            String id = "M-" + masaNo;
            // Seçilen tipe göre VipPC veya StandartPC nesnesi üretiyoruz
            Bilgisayar yeniMasa;
            if ("VIP".equals(tip)) {
                yeniMasa = new VipPC(id, masaNo, saatlikUcret, ekranKarti, monitorHz, ozelOda);
            } else {
                yeniMasa = new StandartPC(id, masaNo, saatlikUcret, ekranKarti, monitorHz);
            }

            masaServisi.kaydet(yeniMasa);
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Yeni masa eklendi -> " + yeniMasa));
        } catch (NumberFormatException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Masa no, saatlik ucret ve monitor Hz sayisal olmalidir."));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // --- KAFE & SIPARIS ---

    private void urunListeleIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (siparisServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Siparis servisi aktif degil."));
            return;
        }
        String ozet = siparisServisi.urunleriListele().stream()
                .map(u -> u.getId() + " - " + u.getAd() + " (" + u.getBirimFiyat() + " TL, Stok: " + u.getStokAdedi() + ")")
                .collect(Collectors.joining(" ; "));
        kaynak.mesajGonder(new MesajPaketi(KomutTipi.URUN_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(),
                ozet.isEmpty() ? "Kayitli urun yok." : ozet));
    }

    private void siparisVerIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (siparisServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Siparis servisi aktif degil."));
            return;
        }
        if (paket.getHedef() == null || !paket.getHedef().contains(":")) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Format: urunId:adet"));
            return;
        }
        try {
            String[] parcalar = paket.getHedef().split(":", 2);
            String urunId = parcalar[0].trim();
            int adet = Integer.parseInt(parcalar[1].trim());
            String sonuc = siparisServisi.siparisVer(kaynak.getKullaniciAdi(), urunId, adet);
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), sonuc));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    private void siparislerimIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak) || siparisServisi == null) {
            return;
        }
        String ozet = siparisServisi.kullaniciSiparisleri(kaynak.getKullaniciAdi()).stream()
                .map(Object::toString)
                .collect(Collectors.joining(" ; "));
        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.SIPARISLERIM, "SUNUCU", kaynak.getKullaniciAdi(),
                ozet.isEmpty() ? "Henuz siparisiniz yok." : ozet));
    }

    // --- BAKIYE & PROFIL ---

    private void bakiyeGorIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak) || kullaniciServisi == null) {
            return;
        }
        kullaniciServisi.adaGoreBul(kaynak.getKullaniciAdi()).ifPresentOrElse(k -> {
            // Bakiye sadece Uye sınıfında tutulduğu için instanceof ile kontrol ediyoruz
            if (k instanceof Uye uye) {
                kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                        String.format("Mevcut bakiye (%s): %.2f TL", uye.getUyelikTipi(), uye.getBakiye())));
            } else {
                kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                        "Yonetici hesabi (" + k.getRol() + ")"));
            }
        }, () -> kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Kullanici bulunamadi.")));
    }

    private void bakiyeYukleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (kullaniciServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Kullanici servisi aktif degil."));
            return;
        }
        if (paket.getHedef() == null || paket.getHedef().isBlank()) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Tutar bos olamaz."));
            return;
        }
        try {
            double tutar = Double.parseDouble(paket.getHedef().trim());
            double yeniBakiye = kullaniciServisi.bakiyeYukle(kaynak.getKullaniciAdi(), tutar).getBakiye();
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    String.format("Bakiye yuklendi. Yeni bakiye: %.2f TL", yeniBakiye)));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // Üyenin ad-soyad ve telefon bilgisini günceller. Format: icerik = "adSoyad;telNo"
    private void profilGuncelleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || kullaniciServisi == null) {
            return;
        }
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik().trim();
        String[] parcalar = icerik.split(";", -1);
        if (parcalar.length < 2) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Format: adSoyad;telNo"));
            return;
        }
        try {
            String adSoyad = parcalar[0].trim();
            String telNo = parcalar[1].trim();
            Kullanici kullanici = kullaniciServisi.adaGoreBul(kaynak.getKullaniciAdi())
                    .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi."));
            if (!(kullanici instanceof Uye uye)) {
                kaynak.mesajGonder(new MesajPaketi(
                        KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                        "Sadece uye hesaplari profil bilgisi guncelleyebilir."));
                return;
            }
            uye.setAdSoyad(adSoyad);
            uye.setTelNo(telNo);
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Profil guncellendi -> Ad Soyad: " + uye.getAdSoyad() + ", Tel: " + uye.getTelNo()));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // Üyelik paketini ECO / GOLD / VIP olarak değiştirir
    private void uyelikGuncelleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || kullaniciServisi == null) {
            return;
        }
        String tipStr = paket.getIcerik() == null ? "" : paket.getIcerik().trim().toUpperCase();
        try {
            UyelikTipi yeniTip = UyelikTipi.valueOf(tipStr);
            Kullanici kullanici = kullaniciServisi.adaGoreBul(kaynak.getKullaniciAdi())
                    .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi."));
            if (!(kullanici instanceof Uye uye)) {
                kaynak.mesajGonder(new MesajPaketi(
                        KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                        "Sadece uye hesaplari uyelik tipi degistirebilir."));
                return;
            }
            uye.setUyelikTipi(yeniTip);
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Uyelik tipiniz guncellendi: " + yeniTip.name()));
        } catch (IllegalArgumentException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Gecersiz uyelik tipi. Kullanilabilir degerler: ECO, GOLD, VIP"));
        }
    }

    // --- TURNUVA, RANK & DUYURU ---

    private void turnuvaListeleIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (turnuvaServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Turnuva servisi aktif degil."));
            return;
        }
        String ozet = turnuvaServisi.siraliListele().stream()
                .map(Object::toString)
                .collect(Collectors.joining(" ; "));
        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.TURNUVA_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(),
                ozet.isEmpty() ? "Aktif turnuva bulunmuyor." : ozet));
    }

    private void turnuvaKatilIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || turnuvaServisi == null) {
            return;
        }
        if (paket.getHedef() == null || paket.getHedef().isBlank()) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Turnuva ID bos olamaz."));
            return;
        }
        try {
            String sonuc = turnuvaServisi.katil(paket.getHedef().trim(), kaynak.getKullaniciAdi());
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), sonuc));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // Tüm üyeleri turnuva puanına göre büyükten küçüğe sıralayıp liderlik tablosu olarak döner
    private void rankListeleIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak) || kullaniciServisi == null) {
            return;
        }
        List<Uye> sirali = kullaniciServisi.tumunuListele().stream()
                .filter(k -> k instanceof Uye)
                .map(k -> (Uye) k)
                .sorted(Comparator.comparingInt(Uye::getTurnuvaPuani).reversed())
                .toList();

        if (sirali.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.RANK_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Henuz siralama verisi yok."));
            return;
        }

        // Konsolda #1, #2 şeklinde okunaklı görünmesi için metni kendimiz birleştiriyoruz
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sirali.size(); i++) {
            Uye u = sirali.get(i);
            if (i > 0) {
                sb.append(" ; ");
            }
            sb.append("#").append(i + 1).append(" ")
                    .append(u.getKullaniciAdi())
                    .append(" (").append(u.getUyelikTipi().name()).append(") - ")
                    .append(u.getTurnuvaPuani()).append(" puan");
        }
        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.RANK_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(), sb.toString()));
    }

    // Aktif duyuru ve kampanyaları listeler (giriş yapan herkes görebilir)
    private void duyuruListeleIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (duyuruDepo == null || duyuruDepo.tumunuGetir().isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.DUYURU_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Aktif duyuru veya kampanya bulunmuyor."));
            return;
        }
        String liste = duyuruDepo.tumunuGetir().stream()
                .map(Duyuru::toString)
                .reduce((a, b) -> a + " ; " + b)
                .orElse("Aktif duyuru bulunmuyor.");
        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.DUYURU_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(), liste));
    }

    // --- ADMIN ISLEMLERI ---

    private void siparisListeleAdminIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak) || siparisServisi == null) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }
        String ozet = siparisServisi.tumSiparisler().stream()
                .map(Object::toString)
                .collect(Collectors.joining(" ; "));
        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.SIPARIS_LISTELE, "SUNUCU", kaynak.getKullaniciAdi(),
                ozet.isEmpty() ? "Kayitli siparis yok." : ozet));
    }

    private void siparisDurumGuncelleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || siparisServisi == null) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }
        try {
            // hedef: siparisId, icerik: HAZIRLANIYOR / TESLIM_EDILDI / IPTAL
            String siparisId = paket.getHedef().trim();
            var yeniDurum = com.erdekgc.model.enums.SiparisDurumu.valueOf(paket.getIcerik().trim().toUpperCase());
            var guncel = siparisServisi.durumGuncelle(siparisId, yeniDurum);
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), "Siparis guncellendi: " + guncel));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    private void stokGuncelleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || siparisServisi == null) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }
        if (paket.getHedef() == null || paket.getHedef().isBlank()
                || paket.getIcerik() == null || paket.getIcerik().isBlank()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Format: hedef=urunId, icerik=yeniStok"));
            return;
        }
        try {
            String urunId = paket.getHedef().trim();
            int yeniStok = Integer.parseInt(paket.getIcerik().trim());
            Urun u = siparisServisi.stokGuncelle(urunId, yeniStok);
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    u.getAd() + " yeni stok: " + u.getStokAdedi()));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    private void turnuvaOlusturIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || turnuvaServisi == null) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Turnuva olusturma yetkiniz yok."));
            return;
        }
        try {
            // Format: id;ad;oyunAdi;maxKatilimci;odulHavuzu
            String[] p = (paket.getIcerik() == null ? "" : paket.getIcerik()).split(";", 5);
            if (p.length < 5) {
                kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                        "Format: id;ad;oyunAdi;maxKatilimci;odulHavuzu"));
                return;
            }
            var t = turnuvaServisi.olustur(p[0].trim(), p[1].trim(), p[2].trim(),
                    Integer.parseInt(p[3].trim()), Double.parseDouble(p[4].trim()));
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), "Turnuva olusturuldu: " + t));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    private void turnuvaDurumGuncelleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || turnuvaServisi == null) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }
        try {
            // hedef: turnuvaId, icerik: DEVAM_EDIYOR / TAMAMLANDI / IPTAL
            String turnuvaId = paket.getHedef().trim();
            var yeniDurum = com.erdekgc.model.enums.TurnuvaDurumu.valueOf(paket.getIcerik().trim().toUpperCase());
            var guncel = turnuvaServisi.durumDegistir(turnuvaId, yeniDurum);
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), "Turnuva guncellendi: " + guncel));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // Admin Only -> üyenin turnuva puanını artırır veya düşürür. hedef = kullaniciAdi, icerik = puan
    private void rankPuanGuncelleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak) || kullaniciServisi == null) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }
        String hedefKullanici = paket.getHedef() == null ? "" : paket.getHedef().trim();
        String puanStr = paket.getIcerik() == null ? "" : paket.getIcerik().trim();
        if (hedefKullanici.isEmpty() || puanStr.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Format: hedef=kullaniciAdi, icerik=eklenecekPuan"));
            return;
        }
        try {
            int eklenecekPuan = Integer.parseInt(puanStr);
            Kullanici kullanici = kullaniciServisi.adaGoreBul(hedefKullanici)
                    .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi: " + hedefKullanici));
            if (!(kullanici instanceof Uye uye)) {
                kaynak.mesajGonder(new MesajPaketi(
                        KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                        "Sadece uye hesaplarina turnuva puani eklenebilir."));
                return;
            }
            uye.turnuvaPuaniEkle(eklenecekPuan);
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    uye.getKullaniciAdi() + " guncel turnuva puani: " + uye.getTurnuvaPuani()));
        } catch (NumberFormatException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Puan tam sayi olmalidir."));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    // Admin Only -> hedef = duyuruId, icerik = "baslik;metin;kampanyaMi(true/false)"
    private void duyuruEkleIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }
        if (duyuruDepo == null) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Duyuru servisi aktif degil."));
            return;
        }
        String id = paket.getHedef() == null ? "" : paket.getHedef().trim();
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik().trim();
        String[] parcalar = icerik.split(";", -1);
        if (id.isEmpty() || parcalar.length < 2) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Format: hedef=id, icerik=baslik;metin;kampanyaMi(true/false)"));
            return;
        }
        String baslik = parcalar[0].trim();
        String metin = parcalar[1].trim();
        boolean kampanyaMi = parcalar.length >= 3 && Boolean.parseBoolean(parcalar[2].trim());

        Duyuru duyuru = new Duyuru(id, baslik, metin, kampanyaMi);
        duyuruDepo.kaydet(duyuru);
        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                "Duyuru/kampanya eklendi: " + duyuru));
    }

    // Admin Only -> hedef = duyuruId
    private void duyuruSilIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }
        if (duyuruDepo == null) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Duyuru servisi aktif degil."));
            return;
        }
        String id = paket.getHedef() == null ? "" : paket.getHedef().trim();
        if (id.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Silinecek duyuru ID bos olamaz."));
            return;
        }
        boolean silindi = duyuruDepo.sil(id);
        if (silindi) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Duyuru silindi: #" + id));
        } else {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Duyuru bulunamadi: #" + id));
        }
    }

    // Sipariş cirosu, masa geliri, en çok satan ürün ve turnuva özetini hesaplayıp tek raporda döner
    private void raporGorIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        if (kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Bu islem icin ADMIN yetkisi gerekli."));
            return;
        }

        double toplamSiparisCiro = 0.0;
        int toplamSiparis = 0;
        int iptalSiparis = 0;
        String enCokSatanUrun = "-";

        // 1) Sipariş tarafı: iptalleri cirodan düşüp en çok satan ürünü gruplayarak buluyoruz
        if (siparisServisi != null) {
            var tumSiparisler = siparisServisi.tumSiparisler();
            toplamSiparis = tumSiparisler.size();

            var gecerliSiparisler = tumSiparisler.stream()
                    .filter(s -> s.getDurum() != com.erdekgc.model.enums.SiparisDurumu.IPTAL)
                    .toList();

            iptalSiparis = toplamSiparis - gecerliSiparisler.size();
            toplamSiparisCiro = gecerliSiparisler.stream()
                    .mapToDouble(com.erdekgc.model.Siparis::getTutar)
                    .sum();

            enCokSatanUrun = gecerliSiparisler.stream()
                    .collect(Collectors.groupingBy(
                            com.erdekgc.model.Siparis::getUrunAdi,
                            Collectors.summingInt(com.erdekgc.model.Siparis::getAdet)))
                    .entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(e -> e.getKey() + " (" + e.getValue() + " adet)")
                    .orElse("-");
        }

        // 2) Turnuva tarafı: toplam turnuva ve katılımcı sayısını topluyoruz
        int turnuvaSayisi = 0;
        int toplamKatilimci = 0;
        if (turnuvaServisi != null) {
            var turnuvalar = turnuvaServisi.siraliListele();
            turnuvaSayisi = turnuvalar.size();
            toplamKatilimci = turnuvalar.stream()
                    .mapToInt(t -> t.getKatilimcilar().size())
                    .sum();
        }

        // 3) Masa tarafı: kapanan masalardan gelen toplam ücreti sipariş cirosuyla topluyoruz
        double toplamMasaCiro = 0.0;
        int kapananMasa = 0;
        if (masaServisi != null) {
            toplamMasaCiro = masaServisi.getToplamMasaGeliri();
            kapananMasa = masaServisi.getKapananMasaSayisi();
        }
        double genelToplamCiro = toplamSiparisCiro + toplamMasaCiro;

        String rapor = String.format(
                "Siparis: %d (Iptal: %d) | Siparis Ciro: %.2f TL | Masa: %d (Gelir: %.2f TL) | Genel Toplam: %.2f TL | En Cok Satan: %s | Turnuva: %d (Katilimci: %d)",
                toplamSiparis, iptalSiparis, toplamSiparisCiro,
                kapananMasa, toplamMasaCiro, genelToplamCiro,
                enCokSatanUrun, turnuvaSayisi, toplamKatilimci);
        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.RAPOR_GOR, "SUNUCU", kaynak.getKullaniciAdi(), rapor));
    }

    // --- YARDIMCI METOTLAR ---

    // Kullanıcının giriş yapmadan diğer komutları çağırmasını engeller
    private boolean girisKontrol(IstemciBaglantisi kaynak) {
        if (kullaniciServisi != null && !kaynak.isGirisYapildi()) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Once giris yapmalisiniz."));
            return false;
        }
        return true;
    }
}