package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.contract.Ucretlendirilebilir;

public abstract class Urun implements Kimlikli<String>, Ucretlendirilebilir {
    private final String id;
    private String ad;
    private double birimFiyat;
    private int stokAdedi;

    protected Urun(String id, String ad, double birimFiyat, int stokAdedi){
        this.id = id;
        this.ad = ad;
        this.birimFiyat = birimFiyat;
        this.stokAdedi = stokAdedi;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getAd() {
        return ad;
    }

    public double getBirimFiyat() {
        return birimFiyat;
    }

    public int getStokAdedi() {
        return stokAdedi;
    }

    public void setStokAdedi(int stokAdedi) {
        this.stokAdedi = stokAdedi;
    }

    @Override
    public double ucretHesapla(int adet) {
        return adet * birimFiyat;
    }

    public abstract String kategoriAdi();
}
