package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.model.enums.Rol;

public abstract class Kullanici implements Kimlikli<String> {
    private final String id;
    private String kullaniciAdi;
    private String sifre;
    private Rol rol;

    protected Kullanici(String id, String kullaniciAdi, String sifre, Rol rol){
        this.id = id;
        this.kullaniciAdi = kullaniciAdi;
        this.sifre = sifre;
        this.rol = rol;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void setKullaniciAdi(String kullaniciAdi) {
        this.kullaniciAdi = kullaniciAdi;
    }

    public Rol getRol() {
        return rol;
    }

    public boolean sifreDogrula(String girilenSifre){
        return this.sifre != null && this.sifre.equals(girilenSifre);
    }

    public abstract String yetkiOzeti();
}
