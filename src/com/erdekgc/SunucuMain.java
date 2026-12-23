package com.erdekgc;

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

public class SunucuMain {
    public static void main(String[] args) {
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

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nSunucu kapatiliyor...");
            sunucu.durdur();
        }));

        try {
            sunucu.baslat();
        } catch (IOException e) {
            System.out.println("Sunucu baslatilamadi: " + e.getMessage());
        }
    }
}