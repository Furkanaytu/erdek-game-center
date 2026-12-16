package com.erdekgc.model;

import com.erdekgc.model.enums.OdaTipi;

import java.time.LocalTime;
import java.util.Objects;

public class GenelSohbetOdasi extends SohbetOdasi {
    private boolean aktif;

    public GenelSohbetOdasi(String id, String odaAdi) {
        super(id, odaAdi, OdaTipi.GENEL);
        this.aktif = true;
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    @Override
    public boolean katilimaUygunMu(String kullaniciId) {
        return aktif && kullaniciId != null && !kullaniciId.isBlank();
    }

    @Override
    public void mesajGonder(String hedef, String icerik) {
        if (!aktif || icerik == null || icerik.isBlank()) {
            return;
        }
        String hedefEtiketi = (hedef == null || hedef.isBlank()) ? getId() : hedef;
        mesajAl(hedefEtiketi, icerik);
    }

    @Override
    public void mesajAl(String gonderen, String icerik) {
        if (!aktif || icerik == null || icerik.isBlank()) {
            return;
        }
        String gonderenEtiketi = Objects.toString(gonderen, "BILINMEYEN").trim();
        String satir = "[" + LocalTime.now().withNano(0) + "] " + gonderenEtiketi + ": " + icerik.trim();
        gecmiseEkle(satir);
    }
}