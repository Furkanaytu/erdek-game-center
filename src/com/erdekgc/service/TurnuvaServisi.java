package com.erdekgc.service;

import com.erdekgc.model.Turnuva;
import com.erdekgc.model.enums.TurnuvaDurumu;
import com.erdekgc.repository.TurnuvaDepo;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// Turnuva oluşturma, sıralı listeleme, katılım ve durum güncelleme servisi
public class TurnuvaServisi {
    private final TurnuvaDepo turnuvaDepo;

    public TurnuvaServisi(TurnuvaDepo turnuvaDepo) {
        this.turnuvaDepo = Objects.requireNonNull(turnuvaDepo, "TurnuvaDepo null olamaz.");
    }

    public Turnuva olustur(String id, String ad, String oyunAdi, int maxKatilimci, double odulHavuzu) {
        if (turnuvaDepo.idIleBul(id).isPresent()) {
            throw new IllegalArgumentException("Bu ID ile turnuva zaten var: " + id);
        }
        Turnuva turnuva = new Turnuva(id, ad, oyunAdi, maxKatilimci, odulHavuzu);
        turnuvaDepo.kaydet(turnuva);
        return turnuva;
    }

    // Turnuva modelindeki Comparable sırasına göre listeler
    public List<Turnuva> siraliListele() {
        return turnuvaDepo.tumunuGetir().stream()
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    public String katil(String turnuvaId, String kullaniciAdi) {
        Turnuva turnuva = turnuvaDepo.idIleBul(turnuvaId)
                .orElseThrow(() -> new IllegalArgumentException("Turnuva bulunamadi: " + turnuvaId));
        if (!turnuva.katilimciEkle(kullaniciAdi)) {
            throw new IllegalStateException("Turnuvaya katilinamadi (kayit kapali, dolu veya zaten kayitli).");
        }
        return kullaniciAdi + " -> " + turnuva.getAd() + " (" + turnuva.getKatilimcilar().size() + "/" + turnuva.getMaxKatilimci() + ")";
    }

    public Turnuva durumDegistir(String turnuvaId, TurnuvaDurumu yeniDurum) {
        Turnuva turnuva = turnuvaDepo.idIleBul(turnuvaId)
                .orElseThrow(() -> new IllegalArgumentException("Turnuva bulunamadi: " + turnuvaId));
        turnuva.setDurum(yeniDurum);
        return turnuva;
    }
}