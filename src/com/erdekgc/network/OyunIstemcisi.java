package com.erdekgc.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Optional;
import java.util.function.Consumer;

public class OyunIstemcisi {
    private final String host;
    private final int port;
    private Socket soket;
    private PrintWriter cikis;
    private Consumer<MesajPaketi> paketDinleyici;
    private volatile boolean bagli;
    private String kullaniciAdi = "MISAFIR";

    public OyunIstemcisi(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void setPaketDinleyici(Consumer<MesajPaketi> paketDinleyici) {
        this.paketDinleyici = paketDinleyici;
    }

    public boolean isBagli() {
        return bagli && soket != null && !soket.isClosed();
    }

    public void baglan() throws IOException {
        this.soket = new Socket(host, port);
        this.cikis = new PrintWriter(soket.getOutputStream(), true);
        this.bagli = true;

        Thread dinleyiciThread = new Thread(this::gelenleriDinle);
        dinleyiciThread.setDaemon(true);
        dinleyiciThread.start();
    }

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

    public void gonder(MesajPaketi paket) {
        if (!isBagli() || cikis == null || paket == null) {
            return;
        }
        cikis.println(MesajSerilestirici.kodla(paket));
    }

    public void mesajGonder(MesajPaketi paket) {
        gonder(paket);
    }

    public void masalariListele() {
        gonder(new MesajPaketi(KomutTipi.MASA_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void masaAc(String masaNo) {
        gonder(new MesajPaketi(KomutTipi.MASA_AC, kullaniciAdi, masaNo, "ac"));
    }

    public void masaKapat(String masaNo, String dakika) {
        gonder(new MesajPaketi(KomutTipi.MASA_KAPAT, kullaniciAdi, masaNo + ":" + dakika, "kapat"));
    }

    public void urunleriListele() {
        gonder(new MesajPaketi(KomutTipi.URUN_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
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

    public void bakiyeGor() {
        gonder(new MesajPaketi(KomutTipi.BAKIYE_GOR, this.kullaniciAdi, "SUNUCU", "bakiye"));
    }

    public void siparisVer(String urunId, String adet) {
        gonder(new MesajPaketi(KomutTipi.SIPARIS_VER, kullaniciAdi, urunId + ":" + adet, "siparis"));
    }

    public void bakiyeYukle(String tutar) {
        gonder(new MesajPaketi(KomutTipi.BAKIYE_YUKLE, kullaniciAdi, tutar, "bakiye"));
    }

    public void girisYap(String kullaniciAdi) {
        if (kullaniciAdi != null && !kullaniciAdi.isBlank()) {
            this.kullaniciAdi = kullaniciAdi.trim();
        }
        gonder(new MesajPaketi(KomutTipi.GIRIS, this.kullaniciAdi, "SUNUCU", "giris"));
    }

    public void lobiyeKatil(String lobiId) {
        gonder(new MesajPaketi(KomutTipi.LOBI_KATIL, kullaniciAdi, lobiId, "katil"));
    }

    public void lobidenAyril(String lobiId) {
        gonder(new MesajPaketi(KomutTipi.LOBI_AYRIL, kullaniciAdi, lobiId, "ayril"));
    }

    public void lobiOlustur(String lobiId, String lobiAdi, String oyunAdi, int maxOyuncu) {
        String icerik = lobiAdi + ";" + oyunAdi + ";" + maxOyuncu;
        gonder(new MesajPaketi(KomutTipi.LOBI_OLUSTUR, kullaniciAdi, lobiId, icerik));
    }

    public void lobileriListele() {
        gonder(new MesajPaketi(KomutTipi.LOBI_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void sohbetGonder(String hedefOda, String mesaj) {
        sohbetGonder(kullaniciAdi, hedefOda, mesaj);
    }

    public void sohbetGonder(String gonderen, String hedefOda, String mesaj) {
        gonder(new MesajPaketi(KomutTipi.SOHBET_GONDER, gonderen, hedefOda, mesaj));
    }

    public void siparislerim() {
        gonder(new MesajPaketi(KomutTipi.SIPARISLERIM, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void turnuvalariListele() {
        gonder(new MesajPaketi(KomutTipi.TURNUVA_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void turnuvaOlustur(String id, String ad, String oyunAdi, int maxKatilimci, double odulHavuzu) {
        String icerik = id + ";" + ad + ";" + oyunAdi + ";" + maxKatilimci + ";" + odulHavuzu;
        gonder(new MesajPaketi(KomutTipi.TURNUVA_OLUSTUR, kullaniciAdi, id, icerik));
    }

    public void turnuvayaKatil(String turnuvaId) {
        gonder(new MesajPaketi(KomutTipi.TURNUVA_KATIL, kullaniciAdi, turnuvaId, "katil"));
    }

    public void tumSiparisleriListele() {
        gonder(new MesajPaketi(KomutTipi.SIPARIS_LISTELE, kullaniciAdi, "SUNUCU", "listele"));
    }

    public void siparisDurumGuncelle(String siparisId, String yeniDurum) {
        gonder(new MesajPaketi(KomutTipi.SIPARIS_DURUM_GUNCELLE, kullaniciAdi, siparisId, yeniDurum));
    }

    public void stokGuncelle(String urunId, String yeniStok) {
        gonder(new MesajPaketi(KomutTipi.STOK_GUNCELLE, kullaniciAdi, urunId, yeniStok));
    }

    public void turnuvaDurumGuncelle(String turnuvaId, String yeniDurum) {
        gonder(new MesajPaketi(KomutTipi.TURNUVA_DURUM_GUNCELLE, kullaniciAdi, turnuvaId, yeniDurum));
    }

    public void raporGor() {
        gonder(new MesajPaketi(KomutTipi.RAPOR_GOR, kullaniciAdi, "SUNUCU", "rapor"));
    }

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