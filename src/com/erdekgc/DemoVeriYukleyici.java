package com.erdekgc;

import com.erdekgc.model.Admin;
import com.erdekgc.model.Icecek;
import com.erdekgc.model.StandartPC;
import com.erdekgc.model.Uye;
import com.erdekgc.model.VipPC;
import com.erdekgc.model.Yiyecek;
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
        // Kullanicilar
        kullaniciServisi.kaydet(new Admin("K-ADMIN", "admin", "1234", "Salon Yoneticisi"));
        kullaniciServisi.kaydet(new Uye("K-1", "furkan", "1234", UyelikTipi.VIP, 500.0));
        kullaniciServisi.kaydet(new Uye("K-2", "ahmet", "1234", UyelikTipi.GOLD, 250.0));
        kullaniciServisi.kaydet(new Uye("K-3", "mehmet", "1234", UyelikTipi.ECO, 100.0));

        // Masalar / Bilgisayarlar
        masaServisi.kaydet(new StandartPC("M-1", 1, 60.0, "RTX 4060", 165));
        masaServisi.kaydet(new StandartPC("M-2", 2, 60.0, "RTX 4060", 165));
        masaServisi.kaydet(new VipPC("M-3", 3, 100.0, "RTX 4080", 240, true));
        masaServisi.kaydet(new VipPC("M-4", 4, 90.0, "RTX 4070 Ti", 240, false));

        // Kafe Urunleri
        siparisServisi.urunKaydet(new Yiyecek("U-1", "Tost", 85.0, 20, true));
        siparisServisi.urunKaydet(new Yiyecek("U-2", "Cips", 45.0, 30, false));
        siparisServisi.urunKaydet(new Icecek("U-3", "Kola", 40.0, 25, 330));
        siparisServisi.urunKaydet(new Icecek("U-4", "Su", 15.0, 50, 500));
    }
}