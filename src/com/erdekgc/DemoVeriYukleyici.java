package com.erdekgc;

import com.erdekgc.model.*;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.service.KullaniciServisi;
import com.erdekgc.service.MasaServisi;
import com.erdekgc.service.SiparisServisi;

public final class DemoVeriYukleyici {
    private DemoVeriYukleyici() {
    }

    public static void yukle(KullaniciServisi kullaniciServisi,
                             MasaServisi masaServisi,
                             SiparisServisi siparisServisi) {
        // 1) Demo Kullanicilar (sifreler otomatik SHA-256 hashlenir)
        kullaniciServisi.kaydet(new Admin("K-ADMIN", "admin", "1234", "Bas Yonetici"));
        kullaniciServisi.uyeKaydet("K-1", "furkan", "1234", UyelikTipi.ECO, 500.0);
        kullaniciServisi.uyeKaydet("K-2", "ahmet", "1234", UyelikTipi.GOLD, 250.0);

        // 2) Demo Masalar (StandartPC ve VipPC constructor imzalarina birebir uyumlu)
        masaServisi.kaydet(new VipPC("M-1", 1, 65.0, "RTX 4070", 240, true));
        masaServisi.kaydet(new StandartPC("M-2", 2, 48.0, "RTX 4060", 165));
        masaServisi.kaydet(new StandartPC("M-3", 3, 40.0, "RTX 3060", 144));

        // 3) Demo Urunler (Yiyecek: sicakServis, Icecek: hacimMl)
        siparisServisi.urunKaydet(new Yiyecek("U-1", "Kasarli Tost", 68.0, 20, true));
        siparisServisi.urunKaydet(new Yiyecek("U-2", "Patates Kizartmasi", 55.0, 15, true));
        siparisServisi.urunKaydet(new Icecek("U-3", "Kola", 35.0, 30, 330));
        siparisServisi.urunKaydet(new Icecek("U-4", "Su", 15.0, 50, 500));
    }
}