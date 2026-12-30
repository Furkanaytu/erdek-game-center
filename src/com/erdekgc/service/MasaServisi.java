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

// Bilgisayar masalarının açılış-kapanış, aktif kullanıcı takibi ve ücret tahsilatını yöneten servis
public class MasaServisi {
    private final BilgisayarDepo bilgisayarDepo;
    private final KullaniciDepo kullaniciDepo;
    // Birden fazla istemci aynı anda masa açıp kapatabileceğinden thread-safe Map kullandık
    private final Map<Integer, String> aktifMasaKullanicilari = new ConcurrentHashMap<>();
    private double toplamMasaGeliri = 0.0;
    private int kapananMasaSayisi = 0;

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

    public double getToplamMasaGeliri() {
        return toplamMasaGeliri;
    }

    public int getKapananMasaSayisi() {
        return kapananMasaSayisi;
    }

    // Masa boşsa durumunu DOLU yapıp oturan kullanıcıyı aktif haritaya kaydeder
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

    // Çifte tahsilat veya bakiye çakışması olmasın diye synchronized
    public synchronized String masaKapatVeTahsilEt(int masaNo, int dakika) {
        if (dakika <= 0) {
            throw new IllegalArgumentException("Kullanim suresi en az 1 dakika olmalidir.");
        }

        Bilgisayar masa = bilgisayarDepo.masaNoIleBul(masaNo)
                .orElseThrow(() -> new IllegalArgumentException("Masa bulunamadi: #" + masaNo));

        String kullaniciAdi = aktifMasaKullanicilari.get(masaNo);
        if (kullaniciAdi == null) {
            throw new IllegalStateException("Masa #" + masaNo + " su an acik degil.");
        }

        // Dakikaya göre ham ücreti hesaplayıp üye ise indirimli tutarı düşüyoruz
        double hamTutar = masa.ucretHesapla(dakika);
        double odenecekTutar = hamTutar;

        Kullanici kullanici = kullaniciDepo.kullaniciAdinaGoreBul(kullaniciAdi)
                .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi: " + kullaniciAdi));

        if (kullanici instanceof Uye uye) {
            odenecekTutar = uye.indirimliTutarHesapla(hamTutar);
            uye.bakiyeDus(odenecekTutar);
        }

        // Ödeme onayı başarısız olursa düşülen bakiyeyi geri iade ediyoruz (rollback mantığı)
        if (!masa.odemeAl(odenecekTutar)) {
            if (kullanici instanceof Uye uye) {
                uye.bakiyeYukle(odenecekTutar);
            }
            throw new IllegalStateException("Masa #" + masaNo + " icin odeme onaylanamadi.");
        }

        // Masa kapatıldıktan sonra tekrar boş duruma çekip rapor sayaçlarını güncelliyoruz
        aktifMasaKullanicilari.remove(masaNo);
        masa.setDurum(com.erdekgc.model.enums.MasaDurumu.BOS);
        toplamMasaGeliri += odenecekTutar;
        kapananMasaSayisi++;
        return String.format("Masa #%d kapatildi (%d dk) | Tahsilat: %.2f TL", masaNo, dakika, odenecekTutar);
    }
}