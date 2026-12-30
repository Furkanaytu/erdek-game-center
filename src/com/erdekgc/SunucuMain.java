package com.erdekgc;

import com.erdekgc.network.OyunSunucusu;
import com.erdekgc.repository.*;
import com.erdekgc.service.*;

import java.io.IOException;
import java.nio.file.Path;

// Tüm depoları, servisleri ve TCP sunucusunu ayağa kaldıran başlangıç sınıfı
public class SunucuMain {
    public static void main(String[] args) {
        int port = 5555;

        // --- DEPOLAR (REPOSITORY) ---
        // Verilerin bellekte tutulacağı depo nesnelerini oluşturuyoruz
        KullaniciDepo kullaniciDepo = new KullaniciDepo();
        BilgisayarDepo bilgisayarDepo = new BilgisayarDepo();
        UrunDepo urunDepo = new UrunDepo();
        LobiDepo lobiDepo = new LobiDepo();
        SohbetOdasiDepo sohbetOdasiDepo = new SohbetOdasiDepo();
        SiparisDepo siparisDepo = new SiparisDepo();
        TurnuvaDepo turnuvaDepo = new TurnuvaDepo();
        DuyuruDepo duyuruDepo = new DuyuruDepo();

        // --- SERVISLER (SERVICE) ---
        // İş kurallarını çalıştıran servislere ilgili depoları bağlıyoruz
        KullaniciServisi kullaniciServisi = new KullaniciServisi(kullaniciDepo);
        MasaServisi masaServisi = new MasaServisi(bilgisayarDepo, kullaniciDepo);
        SiparisServisi siparisServisi = new SiparisServisi(urunDepo, kullaniciDepo, siparisDepo);
        LobiServisi lobiServisi = new LobiServisi(lobiDepo);
        SohbetServisi sohbetServisi = new SohbetServisi(sohbetOdasiDepo, lobiDepo);
        TurnuvaServisi turnuvaServisi = new TurnuvaServisi(turnuvaDepo);

        // --- KALICILIK & VERI YUKLEME ---
        // Varsa data/ klasöründeki JSON dosyalarından önceki kayıtları geri yüklüyoruz
        VeriKalicilikServisi kalicilikServisi = new VeriKalicilikServisi(
                Path.of("data"), kullaniciDepo, bilgisayarDepo, urunDepo, siparisDepo, turnuvaDepo, duyuruDepo);
        try {
            kalicilikServisi.yukleHepsi();
            System.out.println("Kayitli veriler yuklendi.");
        } catch (IOException e) {
            System.out.println("Veri yukleme uyarisi: " + e.getMessage());
        }

        // Kullanıcı deposu tamamen boşsa ilk çalıştırma kabul edip tüm demo verileri yüklüyoruz
        if (kullaniciDepo.tumunuGetir().isEmpty()) {
            System.out.println("Ilk calistirma: demo veriler yukleniyor...");
            DemoVeriYukleyici.yukle(kullaniciServisi, masaServisi, siparisServisi, duyuruDepo);
        } else {
            // Kullanıcılar yüklendiyse ama masa veya duyuru dosyası eksikse sadece boş olanları tamamlıyoruz
            if (bilgisayarDepo.tumunuGetir().isEmpty()) {
                System.out.println("Masa verisi bulunamadi, demo masalar yukleniyor...");
                DemoVeriYukleyici.masalariYukle(masaServisi);
            }
            if (duyuruDepo.tumunuGetir().isEmpty()) {
                System.out.println("Duyuru verisi bulunamadi, demo duyurular yukleniyor...");
                DemoVeriYukleyici.duyurulariYukle(duyuruDepo);
            }
        }

        // --- SUNUCU KURULUMU ---
        OyunSunucusu sunucu = new OyunSunucusu(
                port, sohbetServisi, lobiServisi, kullaniciServisi, masaServisi, siparisServisi);
        sunucu.setTurnuvaServisi(turnuvaServisi);
        sunucu.setDuyuruDepo(duyuruDepo);

        // --- KAPANIS & KAYDETME KANCASI ---
        // Program normal kapanırken veriler kaybolmasın diye son durumu JSON dosyalarına yazıyoruz
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nSunucu kapatiliyor, veriler kaydediliyor...");
            try {
                kalicilikServisi.kaydetHepsi();
            } catch (IOException e) {
                System.out.println("Veri kaydetme hatasi: " + e.getMessage());
            }
            sunucu.durdur();
        }));

        // --- BASLATMA ---
        try {
            sunucu.baslat();
        } catch (IOException e) {
            System.out.println("Sunucu baslatilamadi: " + e.getMessage());
        }
    }
}