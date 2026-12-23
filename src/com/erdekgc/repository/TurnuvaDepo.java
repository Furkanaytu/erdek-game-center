package com.erdekgc.repository;

import com.erdekgc.model.Turnuva;

import java.util.List;

public class TurnuvaDepo extends BellekteDepo<Turnuva, String> {

    public List<Turnuva> oyunaGoreGetir(String oyunAdi) {
        if (oyunAdi == null || oyunAdi.isBlank()) {
            return List.of();
        }
        return tumunuGetir().stream()
                .filter(t -> t.getOyunAdi().equalsIgnoreCase(oyunAdi.trim()))
                .toList();
    }
}