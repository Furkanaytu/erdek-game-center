package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.contract.Siralanabilir;
import com.erdekgc.model.enums.TurnuvaDurumu;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public class Turnuva implements Kimlikli<String>, Siralanabilir<Turnuva> {
    private final String id;
    private final String ad;
    private final String oyunAdi;
    private final int maxKatilimci;
    private final double odulHavuzu;
    private final Set<String> katilimcilar = new LinkedHashSet<>();
    private TurnuvaDurumu durum;

    public Turnuva(String id, String ad, String oyunAdi, int maxKatilimci, double odulHavuzu) {
        this.id = Objects.requireNonNull(id, "Turnuva ID null olamaz.");
        this.ad = Objects.requireNonNull(ad, "Turnuva adi null olamaz.");
        this.oyunAdi = Objects.requireNonNull(oyunAdi, "Oyun adi null olamaz.");
        if (maxKatilimci < 2) {
            throw new IllegalArgumentException("Turnuva kapasitesi en az 2 olmalidir.");
        }
        this.maxKatilimci = maxKatilimci;
        this.odulHavuzu = Math.max(0.0, odulHavuzu);
        this.durum = TurnuvaDurumu.KAYIT_ACIK;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getAd() {
        return ad;
    }

    public String getOyunAdi() {
        return oyunAdi;
    }

    public int getMaxKatilimci() {
        return maxKatilimci;
    }

    public double getOdulHavuzu() {
        return odulHavuzu;
    }

    public TurnuvaDurumu getDurum() {
        return durum;
    }

    public void setDurum(TurnuvaDurumu durum) {
        this.durum = Objects.requireNonNull(durum, "Turnuva durumu null olamaz.");
    }

    public Set<String> getKatilimcilar() {
        return Collections.unmodifiableSet(katilimcilar);
    }

    public boolean katilimciEkle(String kullaniciAdi) {
        if (durum != TurnuvaDurumu.KAYIT_ACIK || katilimcilar.size() >= maxKatilimci) {
            return false;
        }
        return katilimcilar.add(kullaniciAdi.trim());
    }

    @Override
    public int compareTo(Turnuva diger) {
        int odulKiyas = Double.compare(diger.odulHavuzu, this.odulHavuzu);
        if (odulKiyas != 0) {
            return odulKiyas;
        }
        return this.ad.compareToIgnoreCase(diger.ad);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) %d/%d | Odul: %.2f TL | %s",
                id, ad, oyunAdi, katilimcilar.size(), maxKatilimci, odulHavuzu, durum);
    }

    @Override
    public int siralamaPuani() {
        return (int) Math.round(odulHavuzu);
    }
}