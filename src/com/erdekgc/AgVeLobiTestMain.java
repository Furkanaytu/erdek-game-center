package com.erdekgc;

import com.erdekgc.network.OyunIstemcisi;
import com.erdekgc.network.OyunSunucusu;
import com.erdekgc.repository.BilgisayarDepo;
import com.erdekgc.repository.KullaniciDepo;
import com.erdekgc.repository.LobiDepo;
import com.erdekgc.repository.SohbetOdasiDepo;
import com.erdekgc.repository.UrunDepo;
import com.erdekgc.service.KullaniciServisi;
import com.erdekgc.service.LobiServisi;
import com.erdekgc.service.MasaServisi;
import com.erdekgc.service.SiparisServisi;
import com.erdekgc.service.SohbetServisi;

import java.io.IOException;

public class AgVeLobiTestMain {
    public static void main(String[] args) throws Exception {
        int port = 5555;

        KullaniciDepo kullaniciDepo = new KullaniciDepo();
        BilgisayarDepo bilgisayarDepo = new BilgisayarDepo();
        UrunDepo urunDepo = new UrunDepo();
        LobiDepo lobiDepo = new LobiDepo();
        SohbetOdasiDepo sohbetOdasiDepo = new SohbetOdasiDepo();

        KullaniciServisi kullaniciServisi = new KullaniciServisi(kullaniciDepo);
        MasaServisi masaServisi = new MasaServisi(bilgisayarDepo, kullaniciDepo);
        SiparisServisi siparisServisi = new SiparisServisi(urunDepo, kullaniciDepo);
        LobiServisi lobiServisi = new LobiServisi(lobiDepo);
        SohbetServisi sohbetServisi = new SohbetServisi(sohbetOdasiDepo, lobiDepo);

        DemoVeriYukleyici.yukle(kullaniciServisi, masaServisi, siparisServisi);

        OyunSunucusu sunucu = new OyunSunucusu(
                port, sohbetServisi, lobiServisi, kullaniciServisi, masaServisi, siparisServisi);

        Thread sunucuThread = new Thread(() -> {
            try {
                sunucu.baslat();
            } catch (IOException e) {
                System.out.println("Sunucu hatasi: " + e.getMessage());
            }
        });
        sunucuThread.setDaemon(true);
        sunucuThread.start();

        Thread.sleep(400);

        OyunIstemcisi furkan = new OyunIstemcisi("localhost", port);
        furkan.setPaketDinleyici(p -> System.out.println("[FURKAN] " + p.getKomut() + " -> " + p.getIcerik()));

        OyunIstemcisi ahmet = new OyunIstemcisi("localhost", port);
        ahmet.setPaketDinleyici(p -> System.out.println("[AHMET] " + p.getKomut() + " -> " + p.getIcerik()));

        furkan.baglan();
        ahmet.baglan();

        furkan.girisYap("furkan", "1234");
        ahmet.girisYap("ahmet");
        Thread.sleep(200);

        // Lobi & Sohbet
        furkan.lobiOlustur("lobi-1", "Valorant Kadro", "Valorant", 5);
        Thread.sleep(200);
        ahmet.lobiyeKatil("lobi-1");
        Thread.sleep(200);
        furkan.sohbetGonder("lobi-1", "Hazir misiniz?");
        Thread.sleep(200);

        // Masa & Kafe & Bakiye
        furkan.masalariListele();
        Thread.sleep(200);
        furkan.masaAc("1");
        Thread.sleep(200);
        furkan.urunleriListele();
        Thread.sleep(200);
        furkan.siparisVer("U-1", "2");
        Thread.sleep(200);
        furkan.bakiyeYukle("150");
        Thread.sleep(200);
        furkan.masaKapat("1", "60");
        Thread.sleep(300);

        furkan.kapat();
        ahmet.kapat();
        sunucu.durdur();
        System.out.println("Test tamamlandi.");
    }
}