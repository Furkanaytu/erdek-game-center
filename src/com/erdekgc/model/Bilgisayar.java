package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.contract.Ucretlendirilebilir;
import com.erdekgc.model.enums.MasaDurumu;

public abstract class Bilgisayar implements Kimlikli<String>, Ucretlendirilebilir {
    private final String id;
    private final int masaNo;
    private MasaDurumu durum;
    private double saatlikUcret;

    protected Bilgisayar(String id, int masaNo, double saatlikUcret){
        this.id = id;
        this.masaNo = masaNo;
        this.saatlikUcret = saatlikUcret;
        this.durum = MasaDurumu.BOS;
    }

    @Override
    public String getId() {
        return id;
    }

    public int getMasaNo() {
        return masaNo;
    }

    public MasaDurumu getDurum() {
        return durum;
    }

    public void setDurum(MasaDurumu durum) {
        this.durum = durum;
    }

    public double getSaatlikUcret() {
        return saatlikUcret;
    }

    @Override
    public double ucretHesapla(int dakika) {
        return (dakika / 60.0) * saatlikUcret;
    }

    public abstract String donanimOzeti();
}
