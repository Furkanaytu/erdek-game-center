package com.erdekgc.model;

public class Yiyecek extends Urun {
    private final boolean sicakServis;

    public Yiyecek(String id, String ad, double birimFiyat, int stokAdedi, boolean sicakServis) {
        super(id, ad, birimFiyat, stokAdedi);
        this.sicakServis = sicakServis;
    }

    public boolean isSicakServis() {
        return sicakServis;
    }

    @Override
    public String kategoriAdi() {
        return sicakServis ? "Sicak Yiyecek" : "Atistirmalik";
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