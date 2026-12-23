package com.erdekgc.model;

import com.erdekgc.model.enums.Rol;
import com.erdekgc.model.enums.UyelikTipi;

public class Uye extends Kullanici {
    private UyelikTipi uyelikTipi;
    private double bakiye;

    public Uye(String id, String kullaniciAdi, String sifre, UyelikTipi uyelikTipi, double bakiye) {
        super(id, kullaniciAdi, sifre, Rol.UYE);
        this.uyelikTipi = uyelikTipi == null ? UyelikTipi.ECO : uyelikTipi;
        this.bakiye = Math.max(0.0, bakiye);
    }

    public UyelikTipi getUyelikTipi() {
        return uyelikTipi;
    }

    public void setUyelikTipi(UyelikTipi uyelikTipi) {
        if (uyelikTipi != null) {
            this.uyelikTipi = uyelikTipi;
        }
    }

    public double getBakiye() {
        return bakiye;
    }

    public void bakiyeYukle(double tutar) {
        if (tutar <= 0) {
            throw new IllegalArgumentException("Yuklenecek tutar pozitif olmalidir.");
        }
        this.bakiye += tutar;
    }

    public double indirimliTutarHesapla(double hamTutar) {
        return hamTutar * (1.0 - uyelikTipi.getIndirimOrani());
    }

    public void bakiyeDus(double tutar) {
        if (tutar <= 0) {
            throw new IllegalArgumentException("Dusulecek tutar pozitif olmalidir.");
        }
        if (tutar > bakiye) {
            throw new IllegalStateException("Yetersiz bakiye. Mevcut: " + bakiye + " TL, Gerekli: " + tutar + " TL");
        }
        this.bakiye -= tutar;
    }

    @Override
    public String yetkiOzeti() {
        return "UYE (" + uyelikTipi + " - %" + (int) (uyelikTipi.getIndirimOrani() * 100)
                + " indirim) | Bakiye: " + String.format("%.2f", bakiye) + " TL";
    }

    @Override
    public String toString() {
        return getKullaniciAdi() + " [" + yetkiOzeti() + "]";
    }
}