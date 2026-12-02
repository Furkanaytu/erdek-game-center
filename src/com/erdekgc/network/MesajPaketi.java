package com.erdekgc.network;

import java.time.LocalTime;

public class MesajPaketi {
    private final KomutTipi komut;
    private final String gonderen;
    private final String hedef;
    private final String icerik;
    private final LocalTime zaman;

    public MesajPaketi(KomutTipi komut, String gonderen, String hedef, String icerik) {
        this.komut = komut;
        this.gonderen = gonderen;
        this.hedef = hedef;
        this.icerik = icerik;
        this.zaman = LocalTime.now();
    }

    public KomutTipi getKomut() {
        return komut;
    }

    public String getGonderen() {
        return gonderen;
    }

    public String getHedef() {
        return hedef;
    }

    public String getIcerik() {
        return icerik;
    }

    public LocalTime getZaman() {
        return zaman;
    }

    @Override
    public String toString() {
        return "[" + zaman + "] " + komut + " | " + gonderen + " -> " + hedef + ": " + icerik;
    }
}