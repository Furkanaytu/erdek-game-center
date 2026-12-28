package com.erdekgc.network;

import com.erdekgc.model.Kullanici;
import com.erdekgc.model.Lobi;
import com.erdekgc.model.Urun;
import com.erdekgc.model.Uye;
import com.erdekgc.model.enums.Rol;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.repository.LobiDepo;
import com.erdekgc.repository.SohbetOdasiDepo;
import com.erdekgc.service.*;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class OyunSunucusu {
    private final int port;
    private final List<IstemciBaglantisi> bagliIstemciler = new CopyOnWriteArrayList<>();
    private final SohbetServisi sohbetServisi;
    private final LobiServisi lobiServisi;
    private final KullaniciServisi kullaniciServisi;
    private final MasaServisi masaServisi;
    private final SiparisServisi siparisServisi;
    private TurnuvaServisi turnuvaServisi;
    private volatile boolean calisiyor;
    private ServerSocket serverSocket;

    public OyunSunucusu(int port) {
        this(port, new SohbetOdasiDepo(), new LobiDepo());
    }

    private OyunSunucusu(int port, SohbetOdasiDepo sohbetDepo, LobiDepo lobiDepo) {
        this(port, new SohbetServisi(sohbetDepo, lobiDepo), new LobiServisi(lobiDepo), null, null, null);
    }

    public OyunSunucusu(int port, SohbetServisi sohbetServisi, LobiServisi lobiServisi) {
        this(port, sohbetServisi, lobiServisi, null, null, null);
    }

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

    public void baslat() throws IOException {
        serverSocket = new ServerSocket(port);
        calisiyor = true;
        System.out.println("Erdek Game Center sunucusu " + port + " portunda baslatildi.");

        while (calisiyor) {
            try {
                Socket istemciSoketi = serverSocket.accept();
                IstemciBaglantisi baglanti = new IstemciBaglantisi(istemciSoketi, this);
                Thread thread = new Thread(baglanti);
                thread.setDaemon(true);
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

    void istemciCikarildi(IstemciBaglantisi baglanti) {
        bagliIstemciler.remove(baglanti);
        String kullanici = baglanti.getKullaniciAdi();
        if (kullanici == null || kullanici.isBlank()) {
            return;
        }
        String aranan = kullanici.trim();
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

    public void herkeseYayinla(MesajPaketi paket) {
        for (IstemciBaglantisi istemci : bagliIstemciler) {
            istemci.mesajGonder(paket);
        }
    }

    public void lobiyeYayinla(String lobiId, MesajPaketi paket) {
        Optional<Lobi> lobiOpt = lobiServisi.lobiBul(lobiId);
        if (lobiOpt.isEmpty()) {
            return;
        }
        Set<String> uyeler = lobiOpt.get().getOyuncular();
        for (IstemciBaglantisi istemci : bagliIstemciler) {
            String bagliKullanici = istemci.getKullaniciAdi();
            if (bagliKullanici != null && uyeler.stream().anyMatch(u -> u.equalsIgnoreCase(bagliKullanici.trim()))) {
                istemci.mesajGonder(paket);
            }
        }
    }

    public void paketAlindi(IstemciBaglantisi kaynak, MesajPaketi paket) {
        switch (paket.getKomut()) {
            case GIRIS -> girisIsle(kaynak, paket);
            case KAYIT_OL -> kayitOlIsle(kaynak, paket);
            case BAKIYE_GOR -> bakiyeGorIsle(kaynak);
            case LOBI_OLUSTUR -> lobiOlusturIsle(kaynak, paket);
            case LOBI_LISTELE -> lobiListeleIsle(kaynak);
            case LOBI_KATIL -> lobiKatilIsle(kaynak, paket);
            case LOBI_AYRIL -> lobiAyrilIsle(kaynak, paket);
            case SOHBET_GONDER -> sohbetIsle(kaynak, paket);
            case MASA_LISTELE -> masaListeleIsle(kaynak);
            case MASA_AC -> masaAcIsle(kaynak, paket);
            case MASA_KAPAT -> masaKapatIsle(kaynak, paket);
            case URUN_LISTELE -> urunListeleIsle(kaynak);
            case SIPARIS_VER -> siparisVerIsle(kaynak, paket);
            case BAKIYE_YUKLE -> bakiyeYukleIsle(kaynak, paket);
            case STOK_GUNCELLE -> stokGuncelleIsle(kaynak, paket);
            case SIPARISLERIM -> siparislerimIsle(kaynak);
            case TURNUVA_LISTELE -> turnuvaListeleIsle(kaynak);
            case TURNUVA_OLUSTUR -> turnuvaOlusturIsle(kaynak, paket);
            case TURNUVA_KATIL -> turnuvaKatilIsle(kaynak, paket);
            case SIPARIS_LISTELE -> siparisListeleAdminIsle(kaynak);
            case SIPARIS_DURUM_GUNCELLE -> siparisDurumGuncelleIsle(kaynak, paket);
            case TURNUVA_DURUM_GUNCELLE -> turnuvaDurumGuncelleIsle(kaynak, paket);
            case RAPOR_GOR -> raporGorIsle(kaynak);
            default -> kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Desteklenmeyen komut: " + paket.getKomut()));
        }
    }

    private void lobiKatilIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String lobiId = paket.getHedef() == null ? "" : paket.getHedef().trim();
        MesajPaketi yanit = lobiServisi.lobiyeKatil(kaynak.getKullaniciAdi(), lobiId);
        if (yanit.getKomut() == KomutTipi.BASARILI) {
            lobiyeYayinla(lobiId, yanit);
        } else {
            kaynak.mesajGonder(yanit);
        }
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

    private void sohbetIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (!girisKontrol(kaynak)) {
            return;
        }
        String gonderen = kaynak.getKullaniciAdi();
        String hedefOda = (paket.getHedef() == null || paket.getHedef().isBlank())
                ? SohbetServisi.VARSAYILAN_GENEL_ODA_ID
                : paket.getHedef().trim();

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
            String yayinLobiId = hedefSonuc.startsWith("sohbet-")
                    ? hedefSonuc.substring("sohbet-".length())
                    : hedefSonuc;
            lobiyeYayinla(yayinLobiId, sonuc);
        }
    }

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

        String ozet = acikLobiler.stream()
                .map(l -> "[" + l.getId() + "] " + l.toString() + " - Kurucu: " + l.getKurucuId())
                .collect(Collectors.joining(" ; "));

        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.LOBI_LISTELE, "SUNUCU", alici, ozet));
    }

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

    private void girisIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        String kullaniciAdi = paket.getGonderen() == null ? "" : paket.getGonderen().trim();
        String sifre = paket.getIcerik() == null ? "" : paket.getIcerik().trim();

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

    private void kayitOlIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        if (kaynak.getRol() != null && kaynak.getRol() != Rol.ADMIN) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(),
                    "Giris yaptiktan sonra sadece ADMIN yeni uye kaydi olusturabilir."));
            return;
        }

        if (kullaniciServisi == null) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Kullanici servisi aktif degil."));
            return;
        }
        String[] parcalar = (paket.getIcerik() == null ? "" : paket.getIcerik()).split(":", 3);
        if (parcalar.length < 2 || parcalar[0].isBlank() || parcalar[1].isBlank()) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Format: kullaniciAdi:sifre[:bakiye]"));
            return;
        }
        try {
            String yeniAd = parcalar[0].trim();
            String sifre = parcalar[1].trim();
            double bakiye = parcalar.length >= 3 ? Double.parseDouble(parcalar[2].trim()) : 0.0;
            String id = "U-" + System.currentTimeMillis();
            kullaniciServisi.uyeKaydet(id, yeniAd, sifre, UyelikTipi.ECO, bakiye);
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", yeniAd, "Uyelik olusturuldu."));
        } catch (Exception e) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), e.getMessage()));
        }
    }

    private void bakiyeGorIsle(IstemciBaglantisi kaynak) {
        if (!girisKontrol(kaynak) || kullaniciServisi == null) {
            return;
        }
        kullaniciServisi.adaGoreBul(kaynak.getKullaniciAdi()).ifPresentOrElse(k -> {
            if (k instanceof Uye uye) {
                kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                        String.format("Mevcut bakiye (%s): %.2f TL", uye.getUyelikTipi(), uye.getBakiye())));
            } else {
                kaynak.mesajGonder(new MesajPaketi(KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(),
                        "Yonetici hesabi (" + k.getRol() + ")"));
            }
        }, () -> kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Kullanici bulunamadi.")));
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

        int turnuvaSayisi = 0;
        int toplamKatilimci = 0;
        if (turnuvaServisi != null) {
            var turnuvalar = turnuvaServisi.siraliListele();
            turnuvaSayisi = turnuvalar.size();
            toplamKatilimci = turnuvalar.stream()
                    .mapToInt(t -> t.getKatilimcilar().size())
                    .sum();
        }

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

    private boolean girisKontrol(IstemciBaglantisi kaynak) {
        if (kullaniciServisi != null && !kaynak.isGirisYapildi()) {
            kaynak.mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Once giris yapmalisiniz."));
            return false;
        }
        return true;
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
}