package com.erdekgc.model;

import com.erdekgc.model.enums.OdaTipi;

import java.time.LocalTime;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class OyunSohbetOdasi extends SohbetOdasi {
    private final int maxKatilimci;
    private final Set<String> katilimcilar = ConcurrentHashMap.newKeySet();
    private boolean kilitli;

    public OyunSohbetOdasi(String id, String odaAdi, int maxKatilimci) {
        super(id, odaAdi, OdaTipi.OYUN);
        if (maxKatilimci < 2) {
            throw new IllegalArgumentException("Oyun sohbet odasi en az 2 kisilik olmalidir.");
        }
        this.maxKatilimci = maxKatilimci;
        this.kilitli = false;
    }

    public int getMaxKatilimci() {
        return maxKatilimci;
    }

    public boolean isKilitli() {
        return kilitli;
    }

    public void setKilitli(boolean kilitli) {
        this.kilitli = kilitli;
    }

    public Set<String> getKatilimcilar() {
        return Collections.unmodifiableSet(katilimcilar);
    }

    public boolean katilimciEkle(String kullaniciId) {
        if (!katilimaUygunMu(kullaniciId)) {
            return false;
        }
        return katilimcilar.add(kullaniciId.trim());
    }

    public boolean katilimciCikar(String kullaniciId) {
        if (kullaniciId == null) {
            return false;
        }
        return katilimcilar.remove(kullaniciId.trim());
    }

    @Override
    public boolean katilimaUygunMu(String kullaniciId) {
        if (kilitli || kullaniciId == null || kullaniciId.isBlank()) {
            return false;
        }
        String temizId = kullaniciId.trim();
        if (katilimcilar.contains(temizId)) {
            return true;
        }
        return katilimcilar.size() < maxKatilimci;
    }

    @Override
    public void mesajGonder(String hedef, String icerik) {
        if (icerik == null || icerik.isBlank()) {
            return;
        }
        String gonderenEtiketi = (hedef == null || hedef.isBlank()) ? "OYUNCU" : hedef;
        mesajAl(gonderenEtiketi, icerik);
    }

    @Override
    public void mesajAl(String gonderen, String icerik) {
        if (icerik == null || icerik.isBlank()) {
            return;
        }
        String gonderenEtiketi = Objects.toString(gonderen, "BILINMEYEN").trim();
        String satir = "[" + LocalTime.now().withNano(0) + "] [" + getOdaAdi() + "] "
                + gonderenEtiketi + ": " + icerik.trim();
        gecmiseEkle(satir);
    }
}