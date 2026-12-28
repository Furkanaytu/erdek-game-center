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
import java.util.concurrent.atomic.AtomicReference;

public class RaporVeAdminTestMain {
    public static void main(String[] args) throws Exception {
        int port = 5557; // Onceki test portlariyla cakismasin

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

        AtomicReference<String> iptalEdilecekSiparisId = new AtomicReference<>();

        OyunIstemcisi admin = new OyunIstemcisi("localhost", port);
        admin.setPaketDinleyici(p -> System.out.println("[ADMIN]  " + p.getKomut() + " -> " + p.getIcerik()));

        OyunIstemcisi furkan = new OyunIstemcisi("localhost", port);
        furkan.setPaketDinleyici(p -> System.out.println("[FURKAN] " + p.getKomut() + " -> " + p.getIcerik()));

        OyunIstemcisi ahmet = new OyunIstemcisi("localhost", port);
        ahmet.setPaketDinleyici(p -> System.out.println("[AHMET]  " + p.getKomut() + " -> " + p.getIcerik()));

        admin.baglan();
        furkan.baglan();
        ahmet.baglan();

        System.out.println("\n--- 1) GIRISLER ---");
        admin.girisYap("admin", "1234");
        furkan.girisYap("furkan", "1234");
        ahmet.girisYap("ahmet", "1234");
        Thread.sleep(200);

        System.out.println("\n--- 2) TEST VERISI (SIPARIS & TURNUVA) ---");
        furkan.siparisVer("U-1", "2"); // Tost x2
        ahmet.siparisVer("U-1", "1");  // Tost x1 (toplam 3 adet -> en cok satan Tost olmali)
        Thread.sleep(150);
        // Ikinci siparisi iptal etmek icin ID'sini dogrudan depodan alalim
        if (!siparisDepo.tumunuGetir().isEmpty()) {
            iptalEdilecekSiparisId.set(siparisDepo.tumunuGetir().get(0).getId());
        }

        admin.turnuvaOlustur("T-1", "Valorant Gece", "Valorant", 4, 3000);
        Thread.sleep(150);
        furkan.turnuvayaKatil("T-1");
        ahmet.turnuvayaKatil("T-1");
        Thread.sleep(150);

        System.out.println("\n--- 3) NEGATIF YETKI TESTLERI (UYE -> ADMIN KOMUTU) ---");
        furkan.tumSiparisleriListele(); // HATA: ADMIN yetkisi gerekli
        furkan.raporGor();              // HATA: ADMIN yetkisi gerekli
        Thread.sleep(150);

        System.out.println("\n--- 4) ADMIN KOMUTLARI (LISTELE & DURUM GUNCELLE) ---");
        admin.tumSiparisleriListele();
        Thread.sleep(150);
        if (iptalEdilecekSiparisId.get() != null) {
            admin.siparisDurumGuncelle(iptalEdilecekSiparisId.get(), "IPTAL");
        }
        admin.turnuvaDurumGuncelle("T-1", "DEVAM_EDIYOR");
        Thread.sleep(150);

        System.out.println("\n--- 5) GUNLUK RAPOR / KASA OZETI ---");
        // Beklenen: Siparis: 2 (Iptal: 1), ciroda iptal dusulmus olacak, Turnuva: 1 (Katilimci: 2)
        admin.raporGor();
        Thread.sleep(200);

        admin.kapat();
        furkan.kapat();
        ahmet.kapat();
        sunucu.durdur();
        System.out.println("\nRapor ve admin testleri tamamlandi.");
    }
}