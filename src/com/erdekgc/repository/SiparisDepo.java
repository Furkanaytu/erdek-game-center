package com.erdekgc.repository;

import com.erdekgc.model.Siparis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SiparisDepo {
    private final Map<String, Siparis> kayitlar = new ConcurrentHashMap<>();

    public void kaydet(Siparis siparis) {
        kayitlar.put(siparis.getId(), siparis);
    }

    public Optional<Siparis> idIleBul(String id) {
        return Optional.ofNullable(kayitlar.get(id));
    }

    public List<Siparis> tumunuGetir() {
        return new ArrayList<>(kayitlar.values());
    }

    public List<Siparis> kullaniciyaGoreGetir(String kullaniciAdi) {
        return kayitlar.values().stream()
                .filter(s -> s.getKullaniciAdi().equalsIgnoreCase(kullaniciAdi))
                .toList();
    }
}