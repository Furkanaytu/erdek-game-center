package com.erdekgc.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Optional;
import java.util.function.Consumer;

// ---- BU SINIFI YAPAY ZEKA DESTEGI KULLANARAK YAZDIK. ----

// Sunucuya TCP ile bağlanıp mesaj gönderme ve gelen paketleri dinleme işini yapan istemci sınıfı
public class OyunIstemcisi {
    private final String host;
    private final int port;
    private Socket soket;
    private PrintWriter cikis;
    private Consumer<MesajPaketi> paketDinleyici;
    // Dinleyici thread ve ana thread aynı değeri anlık görsün diye volatile kullandık
    private volatile boolean bagli;
    private String kullaniciAdi = "MISAFIR";

    public OyunIstemcisi(String host, int port) {
        this.host = host;
        this.port = port;
    }

    // --- BAGLANTI & TEMEL METOTLAR ---

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    // Paket geldiğinde UI/menü tarafına haber verecek callback'i ayarlar
    public void setPaketDinleyici(Consumer<MesajPaketi> paketDinleyici) {
        this.paketDinleyici = paketDinleyici;
    }

    public boolean isBagli() {
        return bagli && soket != null && !soket.isClosed();
    }

    // Sunucuya bağlanıp gelen mesajlar için arka planda ayrı bir dinleyici thread başlatır
    public void baglan() throws IOException {
        this.soket = new Socket(host, port);
        this.cikis = new PrintWriter(soket.getOutputStream(), true);
        this.bagli = true;

        Thread dinleyiciThread = new Thread(this::gelenleriDinle);
        dinleyiciThread.setDaemon(true); // Ana program kapanınca bu thread de otomatik kapansın
        dinleyiciThread.start();
    }

    // Sunucudan gelen satırları sürekli okuyup pakete çevirir ve dinleyiciye iletir
    private void gelenleriDinle() {
        try (BufferedReader giris = new BufferedReader(new InputStreamReader(soket.getInputStream()))) {
            String satir;
            while (bagli && (satir = giris.readLine()) != null) {
                Optional<MesajPaketi> paketOpt = MesajSerilestirici.coz(satir);
                if (paketOpt.isPresent() && paketDinleyici != null) {
                    paketDinleyici.accept(paketOpt.get());
                }
            }
        } catch (IOException e) {
            if (bagli) {
                System.out.println("Sunucu baglantisi kesildi: " + e.getMessage());
            }
        } finally {
            bagli = false;
        }
    }

    // Paketi string'e çevirip sunucuya yollar
    public void gonder(MesajPaketi paket) {
        if (!isBagli() || cikis == null || paket == null) {
            return;
        }
        cikis.println(MesajSerilestirici.kodla(paket));
    }

    public void mesajGonder(MesajPaketi paket) {
        gonder(paket);
    }

    // --- GIRIS & KAYIT ---

    public void girisYap(String kullaniciAdi) {
        if (kullaniciAdi != null && !kullaniciAdi.isBlank()) {
            this.kullaniciAdi = kullaniciAdi.trim();
        }
        gonder(new MesajPaketi(KomutTipi.GIRIS, this.kullaniciAdi, "SUNUCU", "giris"));
    }

    public void girisYap(String kullaniciAdi, String sifre) {
        if (kullaniciAdi != null && !kullaniciAdi.isBlank()) {
            this.kullaniciAdi = kullaniciAdi.trim();
        }
        gonder(new MesajPaketi(KomutTipi.GIRIS, this.kullaniciAdi, "SUNUCU", sifre == null ? "" : sifre));
    }

    public void kayitOl(String kullaniciAdi, String sifre, double baslangicBakiye) {
        String icerik = kullaniciAdi + ":" + sifre + ":" + baslangicBakiye;
        gonder(new MesajPaketi(KomutTipi.KAYIT_OL, this.kullaniciAdi, "SUNUCU", icerik));
    }

    public void kayitOl(String kullaniciAdi, String sifre, double baslangicBakiye, String adSoyad, String telNo) {
        // Birden fazla bilgiyi tek satırda taşımak için ';' ile birleştiriyoruz
        String icerik = sifre + ";" + baslangicBakiye + ";"
                + (adSoyad == null ? "" : adSoyad.trim()) + ";"
                + (telNo == null ? "" : telNo.trim());
        gonder(new MesajPaketi(
                KomutTipi.KAYIT_OL, kullaniciAdi, kullaniciAdi.trim(), icerik));
    }

    // --- LOBI & SOHBET ---

    public void lobileriListele() {
        gonder(new MesajPaketi(KomutTipi.LOBI_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void lobiOlustur(String lobiId, String lobiAdi, String oyunAdi, int maxOyuncu) {
        String icerik = lobiAdi + ";" + oyunAdi + ";" + maxOyuncu;
        gonder(new MesajPaketi(KomutTipi.LOBI_OLUSTUR, kullaniciAdi, lobiId, icerik));
    }

    public void lobiyeKatil(String lobiId) {
        gonder(new MesajPaketi(KomutTipi.LOBI_KATIL, kullaniciAdi, lobiId, "katil"));
    }

    public void lobidenAyril(String lobiId) {
        gonder(new MesajPaketi(KomutTipi.LOBI_AYRIL, kullaniciAdi, lobiId, "ayril"));
    }

    public void lobiDavetGonder(String hedefKullanici, String lobiId) {
        gonder(new MesajPaketi(
                KomutTipi.LOBI_DAVET_GONDER, kullaniciAdi, hedefKullanici.trim(), lobiId.trim()));
    }

    public void sohbetGonder(String hedefOda, String mesaj) {
        sohbetGonder(kullaniciAdi, hedefOda, mesaj);
    }

    public void sohbetGonder(String gonderen, String hedefOda, String mesaj) {
        gonder(new MesajPaketi(KomutTipi.SOHBET_GONDER, gonderen, hedefOda, mesaj));
    }

    // --- MASA ISLEMLERI ---

    public void masalariListele() {
        gonder(new MesajPaketi(KomutTipi.MASA_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void masaAc(String masaNo) {
        gonder(new MesajPaketi(KomutTipi.MASA_AC, kullaniciAdi, masaNo, "ac"));
    }

    public void masaKapat(String masaNo, String dakika) {
        gonder(new MesajPaketi(KomutTipi.MASA_KAPAT, kullaniciAdi, masaNo + ":" + dakika, "kapat"));
    }

    public void masaEkle(int masaNo, String tip, double saatlikUcret,
                         String ekranKarti, int monitorHz, boolean ozelOda) {
        String icerik = tip.trim().toUpperCase() + ";"
                + saatlikUcret + ";"
                + ekranKarti.trim() + ";"
                + monitorHz + ";"
                + ozelOda;
        gonder(new MesajPaketi(
                KomutTipi.MASA_EKLE, kullaniciAdi, String.valueOf(masaNo), icerik));
    }

    // --- KAFE & SIPARIS ---

    public void urunleriListele() {
        gonder(new MesajPaketi(KomutTipi.URUN_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void siparisVer(String urunId, String adet) {
        gonder(new MesajPaketi(KomutTipi.SIPARIS_VER, kullaniciAdi, urunId + ":" + adet, "siparis"));
    }

    public void siparislerim() {
        gonder(new MesajPaketi(KomutTipi.SIPARISLERIM, kullaniciAdi, "SUNUCU", "listele"));
    }

    // --- BAKIYE & PROFIL ---

    public void bakiyeGor() {
        gonder(new MesajPaketi(KomutTipi.BAKIYE_GOR, this.kullaniciAdi, "SUNUCU", "bakiye"));
    }

    public void bakiyeYukle(String tutar) {
        gonder(new MesajPaketi(KomutTipi.BAKIYE_YUKLE, kullaniciAdi, tutar, "bakiye"));
    }

    public void profilGuncelle(String adSoyad, String telNo) {
        gonder(new MesajPaketi(
                KomutTipi.PROFIL_GUNCELLE, kullaniciAdi, "SUNUCU",
                adSoyad.trim() + ";" + telNo.trim()));
    }

    public void uyelikGuncelle(String uyelikTipi) {
        gonder(new MesajPaketi(
                KomutTipi.UYELIK_GUNCELLE, kullaniciAdi, "SUNUCU",
                uyelikTipi.trim().toUpperCase()));
    }

    // --- TURNUVA, RANK & DUYURU ---

    public void turnuvalariListele() {
        gonder(new MesajPaketi(KomutTipi.TURNUVA_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void turnuvayaKatil(String turnuvaId) {
        gonder(new MesajPaketi(KomutTipi.TURNUVA_KATIL, kullaniciAdi, turnuvaId, "katil"));
    }

    public void rankListele() {
        gonder(new MesajPaketi(
                KomutTipi.RANK_LISTELE, kullaniciAdi, "SUNUCU", ""));
    }

    public void duyurulariListele() {
        gonder(new MesajPaketi(
                KomutTipi.DUYURU_LISTELE, kullaniciAdi, "SUNUCU", ""));
    }

    // --- ADMIN ISLEMLERI ---

    public void tumSiparisleriListele() {
        gonder(new MesajPaketi(KomutTipi.SIPARIS_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void siparisDurumGuncelle(String siparisId, String yeniDurum) {
        gonder(new MesajPaketi(KomutTipi.SIPARIS_DURUM_GUNCELLE, kullaniciAdi, siparisId, yeniDurum));
    }

    public void stokGuncelle(String urunId, String yeniStok) {
        gonder(new MesajPaketi(KomutTipi.STOK_GUNCELLE, kullaniciAdi, urunId, yeniStok));
    }

    public void turnuvaOlustur(String id, String ad, String oyunAdi, int maxKatilimci, double odulHavuzu) {
        String icerik = id + ";" + ad + ";" + oyunAdi + ";" + maxKatilimci + ";" + odulHavuzu;
        gonder(new MesajPaketi(KomutTipi.TURNUVA_OLUSTUR, kullaniciAdi, id, icerik));
    }

    public void turnuvaDurumGuncelle(String turnuvaId, String yeniDurum) {
        gonder(new MesajPaketi(KomutTipi.TURNUVA_DURUM_GUNCELLE, kullaniciAdi, turnuvaId, yeniDurum));
    }

    public void rankPuanGuncelle(String hedefKullanici, int eklenecekPuan) {
        gonder(new MesajPaketi(
                KomutTipi.RANK_PUAN_GUNCELLE, kullaniciAdi, hedefKullanici.trim(),
                String.valueOf(eklenecekPuan)));
    }

    public void duyuruEkle(String id, String baslik, String metin, boolean kampanyaMi) {
        gonder(new MesajPaketi(
                KomutTipi.DUYURU_EKLE, kullaniciAdi, id.trim(),
                baslik.trim() + ";" + metin.trim() + ";" + kampanyaMi));
    }

    public void duyuruSil(String id) {
        gonder(new MesajPaketi(
                KomutTipi.DUYURU_SIL, kullaniciAdi, id.trim(), ""));
    }

    public void raporGor() {
        gonder(new MesajPaketi(KomutTipi.RAPOR_GOR, kullaniciAdi, "SUNUCU", "rapor"));
    }

    // --- KAPATMA ---

    public void kapat() {
        bagli = false;
        try {
            if (soket != null && !soket.isClosed()) {
                soket.close();
            }
        } catch (IOException ignored) {
        }
    }
}