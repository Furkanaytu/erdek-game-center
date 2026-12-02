package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.contract.Mesajlasabilir;
import com.erdekgc.model.enums.OdaTipi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class SohbetOdasi implements Kimlikli<String>, Mesajlasabilir {
    private final String id;
    private String odaAdi;
    private final OdaTipi tip;
    private final List<String> gecmisMesajlar = new ArrayList<>();

    protected SohbetOdasi(String id, String odaAdi, OdaTipi tip){
        this.id = id;
        this.odaAdi = odaAdi;
        this.tip = tip;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getOdaAdi() {
        return odaAdi;
    }

    public OdaTipi getTip() {
        return tip;
    }

    protected void gecmiseEkle(String satir){
        gecmisMesajlar.add(satir);
    }

    public List<String> getGecmisMesajlar(){
        return Collections.unmodifiableList(gecmisMesajlar);
    }

    public abstract boolean katilimaUygunMu(String kullaniciId);
}
