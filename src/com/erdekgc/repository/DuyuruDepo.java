package com.erdekgc.repository;

import com.erdekgc.model.Duyuru;
import java.util.*;

public class DuyuruDepo {
    private final Map<String, Duyuru> duyurular = new LinkedHashMap<>();

    public synchronized void kaydet(Duyuru duyuru) { duyurular.put(duyuru.getId(), duyuru); }
    public synchronized Optional<Duyuru> idIleBul(String id) { return Optional.ofNullable(duyurular.get(id)); }
    public synchronized boolean sil(String id) { return duyurular.remove(id) != null; }
    public synchronized List<Duyuru> tumunuGetir() { return new ArrayList<>(duyurular.values()); }
}