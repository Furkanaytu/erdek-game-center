package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;

public class Duyuru implements Kimlikli<String> {
    private final String id;
    private String baslik;
    private String icerik;
    private final boolean kampanyaMi;

    public Duyuru(String id, String baslik, String icerik, boolean kampanyaMi) {
        this.id = id;
        this.baslik = baslik;
        this.icerik = icerik;
        this.kampanyaMi = kampanyaMi;
    }

    @Override
    public String getId() { return id; }
    public String getBaslik() { return baslik; }
    public String getIcerik() { return icerik; }
    public boolean isKampanyaMi() { return kampanyaMi; }

    @Override
    public String toString() {
        return "[" + (kampanyaMi ? "KAMPANYA" : "DUYURU") + "] #" + id + " - " + baslik + ": " + icerik;
    }
}