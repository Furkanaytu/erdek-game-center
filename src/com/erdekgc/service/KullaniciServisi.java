package com.erdekgc.service;

import com.erdekgc.model.Kullanici;
import com.erdekgc.model.Uye;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.repository.KullaniciDepo;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class KullaniciServisi {
    private final KullaniciDepo kullaniciDepo;

    public KullaniciServisi(KullaniciDepo kullaniciDepo) {
        this.kullaniciDepo = Objects.requireNonNull(kullaniciDepo, "KullaniciDepo null olamaz.");
    }

    public void kaydet(Kullanici kullanici) {
        kullaniciDepo.kaydet(kullanici);
    }

    public Optional<Kullanici> adaGoreBul(String kullaniciAdi) {
        return kullaniciDepo.kullaniciAdinaGoreBul(kullaniciAdi);
    }

    public List<Kullanici> tumunuListele() {
        return kullaniciDepo.tumunuGetir();
    }

    public boolean girisDogrula(String kullaniciAdi, String sifre) {
        return kullaniciDepo.kullaniciAdinaGoreBul(kullaniciAdi)
                .map(k -> k.sifreDogrula(sifre))
                .orElse(false);
    }

    public Uye uyeKaydet(String id, String kullaniciAdi, String sifre, UyelikTipi tip, double baslangicBakiye) {
        if (kullaniciDepo.kullaniciAdinaGoreBul(kullaniciAdi).isPresent()) {
            throw new IllegalArgumentException("Bu kullanici adi zaten kayitli: " + kullaniciAdi);
        }
        Uye yeniUye = new Uye(id, kullaniciAdi, sifre, tip, baslangicBakiye);
        kullaniciDepo.kaydet(yeniUye);
        return yeniUye;
    }

    public double bakiyeYukle(String kullaniciAdi, double tutar) {
        Kullanici kullanici = kullaniciDepo.kullaniciAdinaGoreBul(kullaniciAdi)
                .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi: " + kullaniciAdi));
        if (!(kullanici instanceof Uye uye)) {
            throw new IllegalStateException("Yalnizca uye hesaplarina bakiye yuklenebilir.");
        }
        uye.bakiyeYukle(tutar);
        return uye.getBakiye();
    }
}