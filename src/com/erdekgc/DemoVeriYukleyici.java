package com.erdekgc;

import com.erdekgc.model.Admin;
import com.erdekgc.model.Duyuru;
import com.erdekgc.model.Icecek;
import com.erdekgc.model.StandartPC;
import com.erdekgc.model.VipPC;
import com.erdekgc.model.Yiyecek;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.repository.DuyuruDepo;
import com.erdekgc.service.KullaniciServisi;
import com.erdekgc.service.MasaServisi;
import com.erdekgc.service.SiparisServisi;

// Uygulama ilk kez çalıştığında boş kalmasın diye hazır demo verileri yükleyen yardımcı sınıf
public final class DemoVeriYukleyici {
    // Sadece static metotlar çağrılacağı için dışarıdan nesne üretilmesini engelliyoruz
    private DemoVeriYukleyici() {
    }

    // Tüm demo kullanıcı, masa, ürün ve duyuru verilerini tek seferde depoların içine basar
    public static void yukle(KullaniciServisi kullaniciServisi,
                             MasaServisi masaServisi,
                             SiparisServisi siparisServisi,
                             DuyuruDepo duyuruDepo) {
        // 1) Demo Kullanicilar
        kullaniciServisi.kaydet(new Admin("K-ADMIN", "admin", "1234", "Bas Yonetici"));
        kullaniciServisi.uyeKaydet("K-1", "furkan", "1234", UyelikTipi.ECO, 500.0);
        kullaniciServisi.uyeKaydet("K-2", "ahmet", "1234", UyelikTipi.GOLD, 250.0);

        // 2) Demo Masalar
        masalariYukle(masaServisi);

        // 3) Demo Urunler
        siparisServisi.urunKaydet(new Yiyecek("U-1", "Kasarli Tost", 68.0, 20, true));
        siparisServisi.urunKaydet(new Yiyecek("U-2", "Patates Kizartmasi", 55.0, 15, true));
        siparisServisi.urunKaydet(new Icecek("U-3", "Kola", 35.0, 30, 330));
        siparisServisi.urunKaydet(new Icecek("U-4", "Su", 15.0, 50, 500));

        // 4) Demo Duyurular
        duyurulariYukle(duyuruDepo);
    }

    // Masaları ayrı bir metotta tuttuk ki kullanıcı verisi olsa bile masa dosyası boşsa sadece bunu çağırabilelim
    public static void masalariYukle(MasaServisi masaServisi) {
        masaServisi.kaydet(new VipPC("M-1", 1, 65.0, "RTX 4070", 240, true));
        masaServisi.kaydet(new StandartPC("M-2", 2, 48.0, "RTX 4060", 165));
        masaServisi.kaydet(new StandartPC("M-3", 3, 40.0, "RTX 3060", 144));
    }

    // Duyuru deposu boş kalırsa varsayılan hoş geldin kampanyasını ekler
    public static void duyurulariYukle(DuyuruDepo duyuruDepo) {
        duyuruDepo.kaydet(new Duyuru(
                "D-1",
                "Hos Geldin Kampanyasi",
                "VIP masalarda gece 00:00 sonrasi %20 indirim!",
                true));
    }
}