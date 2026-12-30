package com.erdekgc.network;

import java.util.Optional;

// Ağ üzerinden gönderilen MesajPaketi nesnelerini satır bazlı metne çeviren yardımcı sınıf
public final class MesajSerilestirici {
    private static final String AYRAC = "\\|";
    private static final String YAZIM_AYRACI = "|";

    private MesajSerilestirici() {
    }

    // Paketi KOMUT|GONDEREN|HEDEF|ICERIK formatında tek satır string yapar
    public static String kodla(MesajPaketi paket) {
        // Mesajın içinde '|' geçerse ayraç formatı bozulmasın diye '/' ile değiştiriyoruz
        String guvenliIcerik = paket.getIcerik() == null ? "" : paket.getIcerik().replace("|", "/");
        return paket.getKomut().name()
                + YAZIM_AYRACI + nullBos(paket.getGonderen())
                + YAZIM_AYRACI + nullBos(paket.getHedef())
                + YAZIM_AYRACI + guvenliIcerik;
    }

    // Ağdan gelen satırı parçalayıp MesajPaketi'ne dönüştürür, bozuksa boş Optional döner. Bu sayede bozuk bir paket alındığında uygulama çökmek yerine boş paket döndürür.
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