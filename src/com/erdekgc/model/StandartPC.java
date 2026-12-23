package com.erdekgc.model;

public class StandartPC extends Bilgisayar {
    private final String ekranKarti;
    private final int monitorHz;

    public StandartPC(String id, int masaNo, double saatlikUcret, String ekranKarti, int monitorHz) {
        super(id, masaNo, saatlikUcret);
        this.ekranKarti = ekranKarti;
        this.monitorHz = monitorHz;
    }

    public String getEkranKarti() {
        return ekranKarti;
    }

    public int getMonitorHz() {
        return monitorHz;
    }

    @Override
    public String donanimOzeti() {
        return "Standart PC | " + ekranKarti + " | " + monitorHz + " Hz";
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