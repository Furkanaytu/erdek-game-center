package com.erdekgc.service;

import com.erdekgc.model.Kullanici;
import com.erdekgc.model.Urun;
import com.erdekgc.model.Uye;
import com.erdekgc.repository.KullaniciDepo;
import com.erdekgc.repository.UrunDepo;

import java.util.List;
import java.util.Objects;

public class SiparisServisi {
    private final UrunDepo urunDepo;
    private final KullaniciDepo kullaniciDepo;

    public SiparisServisi(UrunDepo urunDepo, KullaniciDepo kullaniciDepo) {
        this.urunDepo = Objects.requireNonNull(urunDepo, "UrunDepo null olamaz.");
        this.kullaniciDepo = Objects.requireNonNull(kullaniciDepo, "KullaniciDepo null olamaz.");
    }

    public void urunKaydet(Urun urun) {
        urunDepo.kaydet(urun);
    }

    public List<Urun> urunleriListele() {
        return urunDepo.tumunuGetir();
    }

    public List<Urun> stoktakiUrunleriListele() {
        return urunDepo.stoktaOlanlariGetir();
    }

    public String siparisVer(String kullaniciAdi, String urunId, int adet) {
        if (adet <= 0) {
            throw new IllegalArgumentException("Adet en az 1 olmalidir.");
        }
        Urun urun = urunDepo.idIleBul(urunId)
                .orElseThrow(() -> new IllegalArgumentException("Urun bulunamadi: " + urunId));
        if (urun.getStokAdedi() < adet) {
            throw new IllegalStateException("Yetersiz stok (" + urun.getAd() + " kalan: " + urun.getStokAdedi() + ").");
        }

        double hamTutar = urun.ucretHesapla(adet);
        double odenecekTutar = hamTutar;

        Kullanici kullanici = kullaniciDepo.kullaniciAdinaGoreBul(kullaniciAdi)
                .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi: " + kullaniciAdi));

        if (kullanici instanceof Uye uye) {
            odenecekTutar = uye.indirimliTutarHesapla(hamTutar);
            uye.bakiyeDus(odenecekTutar);
        }

        if (!urun.odemeAl(odenecekTutar)) {
            throw new IllegalStateException("Odeme islemi onaylanamadi.");
        }

        urun.setStokAdedi(urun.getStokAdedi() - adet);
        return String.format("%s x%d siparis alindi | Tutar: %.2f TL", urun.getAd(), adet, odenecekTutar);
    }
}