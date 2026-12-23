package com.erdekgc.repository;

import com.erdekgc.model.Turnuva;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class TurnuvaDepo {
    private final Map<String, Turnuva> kayitlar = new ConcurrentHashMap<>();

    public void kaydet(Turnuva turnuva) {
        kayitlar.put(turnuva.getId(), turnuva);
    }

    public Optional<Turnuva> idIleBul(String id) {
        return Optional.ofNullable(kayitlar.get(id));
    }

    public List<Turnuva> tumunuGetir() {
        return new ArrayList<>(kayitlar.values());
    }
}