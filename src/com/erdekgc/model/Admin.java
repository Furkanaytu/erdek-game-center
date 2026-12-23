package com.erdekgc.model;

import com.erdekgc.model.enums.Rol;

public class Admin extends Kullanici {
    private final String unvan;

    public Admin(String id, String kullaniciAdi, String sifre, String unvan) {
        super(id, kullaniciAdi, sifre, Rol.ADMIN);
        this.unvan = (unvan == null || unvan.isBlank()) ? "Salon Yoneticisi" : unvan;
    }

    public String getUnvan() {
        return unvan;
    }

    @Override
    public String yetkiOzeti() {
        return "ADMIN (" + unvan + ") - Tam yonetim yetkisi";
    }

    @Override
    public String toString() {
        return getKullaniciAdi() + " [" + yetkiOzeti() + "]";
    }
}