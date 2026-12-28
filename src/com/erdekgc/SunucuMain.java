package com.erdekgc;

import com.erdekgc.network.OyunSunucusu;
import com.erdekgc.repository.*;
import com.erdekgc.service.*;

import java.io.IOException;
import java.nio.file.Path;

public class SunucuMain {
    public static void main(String[] args) {
        int port = 5555;

        KullaniciDepo kullaniciDepo = new KullaniciDepo();
        BilgisayarDepo bilgisayarDepo = new BilgisayarDepo();
        UrunDepo urunDepo = new UrunDepo();
        LobiDepo lobiDepo = new LobiDepo();
        SohbetOdasiDepo sohbetOdasiDepo = new SohbetOdasiDepo();
        SiparisDepo siparisDepo = new SiparisDepo();
        TurnuvaDepo turnuvaDepo = new TurnuvaDepo();

        TurnuvaServisi turnuvaServisi = new TurnuvaServisi(turnuvaDepo);
        KullaniciServisi kullaniciServisi = new KullaniciServisi(kullaniciDepo);
        MasaServisi masaServisi = new MasaServisi(bilgisayarDepo, kullaniciDepo);
        SiparisServisi siparisServisi = new SiparisServisi(urunDepo, kullaniciDepo, siparisDepo);
        LobiServisi lobiServisi = new LobiServisi(lobiDepo);
        SohbetServisi sohbetServisi = new SohbetServisi(sohbetOdasiDepo, lobiDepo);

        VeriKalicilikServisi kalicilikServisi = new VeriKalicilikServisi(
                Path.of("data"), kullaniciDepo, bilgisayarDepo, urunDepo, siparisDepo, turnuvaDepo);
        try {
            kalicilikServisi.yukleHepsi();
            System.out.println("Kayitli veriler yuklendi.");
        } catch (IOException e) {
            System.out.println("Veri yukleme uyarisi: " + e.getMessage());
        }

        if (kullaniciDepo.tumunuGetir().isEmpty()) {
            System.out.println("Ilk calistirma: demo veriler yukleniyor...");
            DemoVeriYukleyici.yukle(kullaniciServisi, masaServisi, siparisServisi);
        }

        OyunSunucusu sunucu = new OyunSunucusu(
                port, sohbetServisi, lobiServisi, kullaniciServisi, masaServisi, siparisServisi);
        sunucu.setTurnuvaServisi(turnuvaServisi);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nSunucu kapatiliyor, veriler kaydediliyor...");
            try {
                kalicilikServisi.kaydetHepsi();
            } catch (IOException e) {
                System.out.println("Veri kaydetme hatasi: " + e.getMessage());
            }
            sunucu.durdur();
        }));

        try {
            sunucu.baslat();
        } catch (IOException e) {
            System.out.println("Sunucu baslatilamadi: " + e.getMessage());
        }
    }
}