package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.model.enums.LobiDurumu;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Lobi implements Kimlikli<String> {
    private final String id;
    private final String lobiAdi;
    private final String oyunAdi;
    private final String kurucuId;
    private final int maxOyuncu;
    private final OyunSohbetOdasi sohbetOdasi;
    private final Set<String> oyuncular = ConcurrentHashMap.newKeySet();
    private volatile LobiDurumu durum;

    public Lobi(String id, String lobiAdi, String oyunAdi, String kurucuId, int maxOyuncu) {
        this.id = Objects.requireNonNull(id, "Lobi id null olamaz.");
        this.lobiAdi = Objects.requireNonNull(lobiAdi, "Lobi adi null olamaz.");
        this.oyunAdi = Objects.requireNonNull(oyunAdi, "Oyun adi null olamaz.");
        this.kurucuId = Objects.requireNonNull(kurucuId, "Kurucu id null olamaz.");
        if (maxOyuncu < 2) {
            throw new IllegalArgumentException("Lobi kapasitesi en az 2 olmalidir.");
        }
        this.maxOyuncu = maxOyuncu;
        this.sohbetOdasi = new OyunSohbetOdasi("sohbet-" + id, lobiAdi + " Sohbeti", maxOyuncu);
        this.durum = LobiDurumu.ACIK;
        oyuncuKatil(kurucuId);
    }

    @Override
    public String getId() {
        return id;
    }

    public String getLobiAdi() {
        return lobiAdi;
    }

    public String getOyunAdi() {
        return oyunAdi;
    }

    public String getKurucuId() {
        return kurucuId;
    }

    public int getMaxOyuncu() {
        return maxOyuncu;
    }

    public OyunSohbetOdasi getSohbetOdasi() {
        return sohbetOdasi;
    }

    public LobiDurumu getDurum() {
        return durum;
    }

    public Set<String> getOyuncular() {
        return Collections.unmodifiableSet(oyuncular);
    }

    public synchronized boolean oyuncuKatil(String kullaniciId) {
        if (kullaniciId == null || kullaniciId.isBlank()) {
            return false;
        }
        if (durum != LobiDurumu.ACIK) {
            return false;
        }
        String temizId = kullaniciId.trim();
        if (oyuncular.contains(temizId)) {
            return true;
        }
        if (oyuncular.size() >= maxOyuncu) {
            durum = LobiDurumu.DOLU;
            return false;
        }

        boolean eklendi = oyuncular.add(temizId);
        if (eklendi) {
            sohbetOdasi.katilimciEkle(temizId);
            if (oyuncular.size() >= maxOyuncu) {
                durum = LobiDurumu.DOLU;
            }
        }
        return eklendi;
    }

    public synchronized boolean oyuncuAyril(String kullaniciId) {
        if (kullaniciId == null || kullaniciId.isBlank()) {
            return false;
        }
        String temizId = kullaniciId.trim();
        boolean cikarildi = oyuncular.remove(temizId);
        if (cikarildi) {
            sohbetOdasi.katilimciCikar(temizId);
            if (oyuncular.isEmpty()) {
                durum = LobiDurumu.KAPALI;
                sohbetOdasi.setKilitli(true);
            } else if (durum == LobiDurumu.DOLU && oyuncular.size() < maxOyuncu) {
                durum = LobiDurumu.ACIK;
            }
        }
        return cikarildi;
    }

    public synchronized boolean oyunuBaslat() {
        if (oyuncular.size() < 2 || durum == LobiDurumu.KAPALI || durum == LobiDurumu.OYUNDA) {
            return false;
        }
        durum = LobiDurumu.OYUNDA;
        return true;
    }

    public synchronized void kapat() {
        durum = LobiDurumu.KAPALI;
        sohbetOdasi.setKilitli(true);
    }

    @Override
    public String toString() {
        return lobiAdi + " (" + oyunAdi + ") [" + oyuncular.size() + "/" + maxOyuncu + " - " + durum + "]";
    }
}