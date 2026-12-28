package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.model.enums.Rol;
import com.erdekgc.service.SifreAraci;

public abstract class Kullanici implements Kimlikli<String> {
    private final String id;
    private String kullaniciAdi;
    private String sifre;
    private Rol rol;

    protected Kullanici(String id, String kullaniciAdi, String sifre, Rol rol){
        this.id = id;
        this.kullaniciAdi = kullaniciAdi;
        this.sifre = SifreAraci.hashlenmisMi(sifre) ? sifre : SifreAraci.sha256(sifre);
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
    public String getSifre(){
        return sifre;
    }

    public boolean sifreDogrula(String girilenSifre) {
        if (this.sifre == null || girilenSifre == null) {
            return false;
        }
        String girilenHash = SifreAraci.hashlenmisMi(girilenSifre)
                ? girilenSifre
                : SifreAraci.sha256(girilenSifre);
        return this.sifre.equals(girilenHash);
    }

    public abstract String yetkiOzeti();
}
