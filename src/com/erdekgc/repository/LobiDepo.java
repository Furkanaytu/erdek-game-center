package com.erdekgc.repository;

import com.erdekgc.model.Lobi;
import com.erdekgc.model.enums.LobiDurumu;

import java.util.List;

public class LobiDepo extends BellekteDepo<Lobi, String> {

    public List<Lobi> durumaGoreGetir(LobiDurumu durum) {
        if (durum == null) {
            return List.of();
        }
        return filtrele(lobi -> lobi.getDurum() == durum);
    }

    public List<Lobi> acikLobileriGetir() {
        return durumaGoreGetir(LobiDurumu.ACIK);
    }

    public List<Lobi> oyunaGoreGetir(String oyunAdi) {
        if (oyunAdi == null || oyunAdi.isBlank()) {
            return List.of();
        }
        String aranan = oyunAdi.trim();
        return filtrele(lobi -> lobi.getOyunAdi().equalsIgnoreCase(aranan));
    }
}