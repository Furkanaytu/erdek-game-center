package com.erdekgc.service;

import com.erdekgc.model.Bilgisayar;
import com.erdekgc.model.Kullanici;
import com.erdekgc.model.Uye;
import com.erdekgc.model.enums.MasaDurumu;
import com.erdekgc.repository.BilgisayarDepo;
import com.erdekgc.repository.KullaniciDepo;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class MasaServisi {
    private final BilgisayarDepo bilgisayarDepo;
    private final KullaniciDepo kullaniciDepo;
    private final Map<Integer, String> aktifMasaKullanicilari = new ConcurrentHashMap<>();

    public MasaServisi(BilgisayarDepo bilgisayarDepo, KullaniciDepo kullaniciDepo) {
        this.bilgisayarDepo = Objects.requireNonNull(bilgisayarDepo, "BilgisayarDepo null olamaz.");
        this.kullaniciDepo = Objects.requireNonNull(kullaniciDepo, "KullaniciDepo null olamaz.");
    }

    public void kaydet(Bilgisayar bilgisayar) {
        bilgisayarDepo.kaydet(bilgisayar);
    }

    public List<Bilgisayar> tumMasalariListele() {
        return bilgisayarDepo.tumunuGetir();
    }

    public List<Bilgisayar> musaitMasalariListele() {
        return bilgisayarDepo.durumaGoreGetir(MasaDurumu.BOS);
    }

    public Optional<Bilgisayar> masaNoIleBul(int masaNo) {
        return bilgisayarDepo.masaNoIleBul(masaNo);
    }

    public String masaAc(int masaNo, String kullaniciAdi) {
        Bilgisayar masa = bilgisayarDepo.masaNoIleBul(masaNo)
                .orElseThrow(() -> new IllegalArgumentException("Masa bulunamadi: #" + masaNo));
        if (masa.getDurum() != MasaDurumu.BOS) {
            throw new IllegalStateException("Masa #" + masaNo + " su an bos degil (" + masa.getDurum() + ").");
        }
        masa.setDurum(MasaDurumu.DOLU);
        aktifMasaKullanicilari.put(masaNo, kullaniciAdi);
        return "Masa #" + masaNo + " " + kullaniciAdi + " icin acildi.";
    }

    public String masaKapatVeTahsilEt(int masaNo, int dakika) {
        Bilgisayar masa = bilgisayarDepo.masaNoIleBul(masaNo)
                .orElseThrow(() -> new IllegalArgumentException("Masa bulunamadi: #" + masaNo));
        if (masa.getDurum() != MasaDurumu.DOLU) {
            throw new IllegalStateException("Masa #" + masaNo + " zaten acik degil.");
        }

        String aktifKullanici = aktifMasaKullanicilari.remove(masaNo);
        double hamTutar = masa.ucretHesapla(dakika);
        double odenecekTutar = hamTutar;

        if (aktifKullanici != null) {
            Optional<Kullanici> kulOpt = kullaniciDepo.kullaniciAdinaGoreBul(aktifKullanici);
            if (kulOpt.isPresent() && kulOpt.get() instanceof Uye uye) {
                odenecekTutar = uye.indirimliTutarHesapla(hamTutar);
                uye.bakiyeDus(odenecekTutar);
            }
        }

        if (!masa.odemeAl(odenecekTutar)) {
            throw new IllegalStateException("Masa odemesi onaylanamadi.");
        }

        masa.setDurum(MasaDurumu.BOS);
        return String.format("Masa #%d kapatildi (%d dk) | Tahsilat: %.2f TL", masaNo, dakika, odenecekTutar);
    }
}