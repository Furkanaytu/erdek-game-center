package com.erdekgc.repository;

import com.erdekgc.model.Urun;
import java.util.List;
import java.util.Optional;

public class UrunDepo extends BellekteDepo<Urun, String> {
    public Optional<Urun> adaGoreBul(String ad) {
        if (ad == null || ad.isBlank()) {
            return Optional.empty();
        }
        String aranan = ad.trim();
        return filtrele(u -> u.getAd().equalsIgnoreCase(aranan))
                .stream()
                .findFirst();
    }

    public List<Urun> stoktaOlanlariGetir() {
        return filtrele(u -> u.getStokAdedi() > 0);
    }
}