package com.erdekgc.service;

import com.erdekgc.model.Kullanici;
import com.erdekgc.model.Uye;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.repository.KullaniciDepo;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

// Kullanıcı kayıt, giriş doğrulama ve bakiye yükleme iş kurallarını yöneten servis
public class KullaniciServisi {
    private final KullaniciDepo kullaniciDepo;

    public KullaniciServisi(KullaniciDepo kullaniciDepo) {
        this.kullaniciDepo = Objects.requireNonNull(kullaniciDepo, "KullaniciDepo null olamaz.");
    }

    // Aynı anda iki kayıt gelirse kullanıcı adı çakışmasın diye synchronized
    public synchronized Uye kayitOl(String kullaniciAdi, String sifre, UyelikTipi tip) {
        if (kullaniciAdi == null || kullaniciAdi.isBlank() || sifre == null || sifre.isBlank()) {
            throw new IllegalArgumentException("Kullanici adi ve sifre bos olamaz.");
        }
        String temizAd = kullaniciAdi.trim();
        // Büyük/küçük harf farkı olmadan aynı isim var mı diye bakıyoruz
        boolean varMi = kullaniciDepo.tumunuGetir().stream()
                .anyMatch(k -> k.getKullaniciAdi().equalsIgnoreCase(temizAd));
        if (varMi) {
            throw new IllegalArgumentException("Bu kullanici adi zaten alinmis: " + temizAd);
        }
        String id = "K-" + (kullaniciDepo.tumunuGetir().size() + 1);
        Uye yeni = new Uye(id, temizAd, sifre, tip != null ? tip : UyelikTipi.ECO, 0.0);
        kullaniciDepo.kaydet(yeni);
        return yeni;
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

    // Kullanıcıyı bulursa şifreyi doğrular, bulamazsa false döner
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

    // Aynı anda bakiye güncellenirse tutar kaybı olmasın diye kilitliyoruz
    public synchronized Uye bakiyeYukle(String kullaniciAdi, double tutar) {
        if (tutar <= 0) {
            throw new IllegalArgumentException("Yuklenecek tutar 0'dan buyuk olmali.");
        }
        Kullanici k = kullaniciDepo.tumunuGetir().stream()
                .filter(u -> u.getKullaniciAdi().equalsIgnoreCase(kullaniciAdi))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi: " + kullaniciAdi));
        // Bakiye alanı sadece Uye sınıfında olduğu için tip kontrolü yapıyoruz
        if (!(k instanceof Uye uye)) {
            throw new IllegalArgumentException("Sadece UYE hesaplarina bakiye yuklenebilir.");
        }
        uye.bakiyeYukle(tutar);
        return uye;
    }
}