package com.erdekgc.test;

import com.erdekgc.DemoVeriYukleyici;
import com.erdekgc.network.OyunIstemcisi;
import com.erdekgc.network.OyunSunucusu;
import com.erdekgc.repository.BilgisayarDepo;
import com.erdekgc.repository.KullaniciDepo;
import com.erdekgc.repository.LobiDepo;
import com.erdekgc.repository.SiparisDepo;
import com.erdekgc.repository.SohbetOdasiDepo;
import com.erdekgc.repository.TurnuvaDepo;
import com.erdekgc.repository.UrunDepo;
import com.erdekgc.service.KullaniciServisi;
import com.erdekgc.service.LobiServisi;
import com.erdekgc.service.MasaServisi;
import com.erdekgc.service.SiparisServisi;
import com.erdekgc.service.SohbetServisi;
import com.erdekgc.service.TurnuvaServisi;

import java.io.IOException;

public class MasaGelirVeRaporTestMain {
    public static void main(String[] args) throws Exception {
        int port = 5558; // Onceki test portlariyla cakismasin

        KullaniciDepo kullaniciDepo = new KullaniciDepo();
        BilgisayarDepo bilgisayarDepo = new BilgisayarDepo();
        UrunDepo urunDepo = new UrunDepo();
        LobiDepo lobiDepo = new LobiDepo();
        SohbetOdasiDepo sohbetOdasiDepo = new SohbetOdasiDepo();
        SiparisDepo siparisDepo = new SiparisDepo();
        TurnuvaDepo turnuvaDepo = new TurnuvaDepo();

        KullaniciServisi kullaniciServisi = new KullaniciServisi(kullaniciDepo);
        MasaServisi masaServisi = new MasaServisi(bilgisayarDepo, kullaniciDepo);
        SiparisServisi siparisServisi = new SiparisServisi(urunDepo, kullaniciDepo, siparisDepo);
        LobiServisi lobiServisi = new LobiServisi(lobiDepo);
        SohbetServisi sohbetServisi = new SohbetServisi(sohbetOdasiDepo, lobiDepo);
        TurnuvaServisi turnuvaServisi = new TurnuvaServisi(turnuvaDepo);

        DemoVeriYukleyici.yukle(kullaniciServisi, masaServisi, siparisServisi);

        OyunSunucusu sunucu = new OyunSunucusu(
                port, sohbetServisi, lobiServisi, kullaniciServisi, masaServisi, siparisServisi);
        sunucu.setTurnuvaServisi(turnuvaServisi);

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

        OyunIstemcisi admin = new OyunIstemcisi("localhost", port);
        admin.setPaketDinleyici(p -> System.out.println("[ADMIN]  " + p.getKomut() + " -> " + p.getIcerik()));

        OyunIstemcisi furkan = new OyunIstemcisi("localhost", port);
        furkan.setPaketDinleyici(p -> System.out.println("[FURKAN] " + p.getKomut() + " -> " + p.getIcerik()));

        admin.baglan();
        furkan.baglan();

        System.out.println("\n--- 1) GIRISLER ---");
        admin.girisYap("admin", "1234");
        furkan.girisYap("furkan", "1234");
        Thread.sleep(200);

        System.out.println("\n--- 2) MASA ACMA VE KAPATMA ---");
        String masaNo = "1"; // veya: String.valueOf(bilgisayarDepo.tumunuGetir().get(0).getMasaNo());
        furkan.masaAc(masaNo);
        Thread.sleep(150);
        furkan.masaKapat(masaNo, "60");
        Thread.sleep(150);

        System.out.println("\n--- 3) SIPARIS VE TURNUVA ---");
        furkan.siparisVer("U-1", "1");
        Thread.sleep(150);
        admin.turnuvaOlustur("T-1", "CS2 Gece", "CS2", 4, 2000);
        Thread.sleep(150);
        furkan.turnuvayaKatil("T-1");
        Thread.sleep(150);

        System.out.println("\n--- 4) RAPOR_GOR (MASA + SIPARIS + GENEL TOPLAM) ---");
        System.out.println("MasaServisi -> Kapanan Masa: " + masaServisi.getKapananMasaSayisi()
                + " | Toplam Masa Geliri: " + masaServisi.getToplamMasaGeliri() + " TL");
        admin.raporGor();
        Thread.sleep(200);

        admin.kapat();
        furkan.kapat();
        sunucu.durdur();
        System.out.println("\nMasa gelir ve rapor testi tamamlandi.");
    }
}