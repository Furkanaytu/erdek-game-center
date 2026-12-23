package com.erdekgc.repository;

import com.erdekgc.model.Siparis;

import java.util.List;

public class SiparisDepo extends BellekteDepo<Siparis, String> {

    public List<Siparis> kullaniciyaGoreGetir(String kullaniciAdi) {
        if (kullaniciAdi == null || kullaniciAdi.isBlank()) {
            return List.of();
        }
        return tumunuGetir().stream()
                .filter(s -> s.getKullaniciAdi().equalsIgnoreCase(kullaniciAdi.trim()))
                .toList();
    }
}