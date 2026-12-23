package com.erdekgc.model;

public class VipPC extends Bilgisayar {
    private final String ekranKarti;
    private final int monitorHz;
    private final boolean ozelOda;

    public VipPC(String id, int masaNo, double saatlikUcret, String ekranKarti, int monitorHz, boolean ozelOda) {
        super(id, masaNo, saatlikUcret);
        this.ekranKarti = ekranKarti;
        this.monitorHz = monitorHz;
        this.ozelOda = ozelOda;
    }

    public String getEkranKarti() {
        return ekranKarti;
    }

    public int getMonitorHz() {
        return monitorHz;
    }

    public boolean isOzelOda() {
        return ozelOda;
    }

    @Override
    public String donanimOzeti() {
        return "VIP PC | " + ekranKarti + " | " + monitorHz + " Hz"
                + (ozelOda ? " | Ozel Oda" : "");
    }

    @Override
    public boolean odemeAl(double tutar) {
        return tutar > 0;
    }

    @Override
    public String toString() {
        return "Masa #" + getMasaNo() + " [" + getDurum() + "] - " + donanimOzeti()
                + " (" + getSaatlikUcret() + " TL/saat)";
    }
}