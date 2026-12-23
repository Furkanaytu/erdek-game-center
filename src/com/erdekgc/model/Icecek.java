package com.erdekgc.model;

public class Icecek extends Urun {
    private final int hacimMl;

    public Icecek(String id, String ad, double birimFiyat, int stokAdedi, int hacimMl) {
        super(id, ad, birimFiyat, stokAdedi);
        this.hacimMl = hacimMl;
    }

    public int getHacimMl() {
        return hacimMl;
    }

    @Override
    public String kategoriAdi() {
        return "Icecek (" + hacimMl + " ml)";
    }

    @Override
    public boolean odemeAl(double tutar) {
        return tutar > 0;
    }

    @Override
    public String toString() {
        return getAd() + " (" + kategoriAdi() + ") - " + getBirimFiyat()
                + " TL [Stok: " + getStokAdedi() + "]";
    }
}