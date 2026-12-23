package com.erdekgc.repository;

import com.erdekgc.model.Kullanici;
import java.util.Optional;

public class KullaniciDepo extends BellekteDepo<Kullanici, String> {
    public Optional<Kullanici> kullaniciAdinaGoreBul(String kullaniciAdi) {
        if (kullaniciAdi == null || kullaniciAdi.isBlank()) {
            return Optional.empty();
        }
        String aranan = kullaniciAdi.trim();
        return filtrele(k -> k.getKullaniciAdi().equalsIgnoreCase(aranan))
                .stream()
                .findFirst();
    }
}