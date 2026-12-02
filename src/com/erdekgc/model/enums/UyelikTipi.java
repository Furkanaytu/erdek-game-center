package com.erdekgc.model.enums;

public enum UyelikTipi {
    ECO(0.0),
    GOLD(0.10),
    VIP(0.20);

    private final double indirimOrani;

    UyelikTipi(double indirimOrani) {
        this.indirimOrani = indirimOrani;
    }

    public double getIndirimOrani() {
        return indirimOrani;
    }
}