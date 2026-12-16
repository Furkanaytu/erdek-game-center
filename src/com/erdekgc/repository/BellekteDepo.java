package com.erdekgc.repository;

import com.erdekgc.contract.Depo;
import com.erdekgc.contract.Kimlikli;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public class BellekteDepo<T extends Kimlikli<ID>, ID> implements Depo<T, ID> {
    protected final Map<ID, T> kayitlar = new ConcurrentHashMap<>();

    @Override
    public void kaydet(T nesne) {
        Objects.requireNonNull(nesne, "Kaydedilecek nesne null olamaz.");
        ID id = Objects.requireNonNull(nesne.getId(), "Nesne kimligi (id) null olamaz.");
        kayitlar.put(id, nesne);
    }

    @Override
    public Optional<T> idIleBul(ID id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(kayitlar.get(id));
    }

    @Override
    public List<T> tumunuGetir() {
        return new ArrayList<>(kayitlar.values());
    }

    @Override
    public boolean sil(ID id) {
        if (id == null) {
            return false;
        }
        return kayitlar.remove(id) != null;
    }

    public List<T> filtrele(Predicate<T> kosul) {
        Objects.requireNonNull(kosul, "Filtre kosulu null olamaz.");
        return kayitlar.values().stream()
                .filter(kosul)
                .toList();
    }

    public boolean varMi(ID id) {
        return id != null && kayitlar.containsKey(id);
    }

    public int boyut() {
        return kayitlar.size();
    }

    public void temizle() {
        kayitlar.clear();
    }
}