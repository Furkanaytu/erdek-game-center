package com.erdekgc.network;

import java.util.Optional;

public final class MesajSerilestirici {
    private static final String AYRAC = "\\|";
    private static final String YAZIM_AYRACI = "|";

    private MesajSerilestirici() {
    }

    public static String kodla(MesajPaketi paket) {
        String guvenliIcerik = paket.getIcerik() == null ? "" : paket.getIcerik().replace("|", "/");
        return paket.getKomut().name()
                + YAZIM_AYRACI + nullBos(paket.getGonderen())
                + YAZIM_AYRACI + nullBos(paket.getHedef())
                + YAZIM_AYRACI + guvenliIcerik;
    }

    public static Optional<MesajPaketi> coz(String satir) {
        if (satir == null || satir.isBlank()) {
            return Optional.empty();
        }
        String[] parcalar = satir.split(AYRAC, 4);
        if (parcalar.length < 4) {
            return Optional.empty();
        }
        try {
            KomutTipi komut = KomutTipi.valueOf(parcalar[0].trim());
            String gonderen = parcalar[1];
            String hedef = parcalar[2];
            String icerik = parcalar[3];
            return Optional.of(new MesajPaketi(komut, gonderen, hedef, icerik));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static String nullBos(String deger) {
        return deger == null ? "" : deger;
    }
}