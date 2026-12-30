package com.erdekgc.service;

import com.erdekgc.model.Kullanici;
import com.erdekgc.model.Siparis;
import com.erdekgc.model.Urun;
import com.erdekgc.model.Uye;
import com.erdekgc.model.enums.SiparisDurumu;
import com.erdekgc.repository.KullaniciDepo;
import com.erdekgc.repository.SiparisDepo;
import com.erdekgc.repository.UrunDepo;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

// Kafe ürünleri, stok yönetimi ve sipariş oluşturma/durum güncelleme işlemlerini yöneten servis
public class SiparisServisi {
    private final UrunDepo urunDepo;
    private final KullaniciDepo kullaniciDepo;
    private final SiparisDepo siparisDepo;

    public SiparisServisi(UrunDepo urunDepo, KullaniciDepo kullaniciDepo) {
        this(urunDepo, kullaniciDepo, new SiparisDepo());
    }

    public SiparisServisi(UrunDepo urunDepo, KullaniciDepo kullaniciDepo, SiparisDepo siparisDepo) {
        this.urunDepo = Objects.requireNonNull(urunDepo, "UrunDepo null olamaz.");
        this.kullaniciDepo = Objects.requireNonNull(kullaniciDepo, "KullaniciDepo null olamaz.");
        this.siparisDepo = siparisDepo;
    }

    public List<Siparis> kullaniciSiparisleri(String kullaniciAdi) {
        if (siparisDepo == null || kullaniciAdi == null || kullaniciAdi.isBlank()) {
            return List.of();
        }
        return siparisDepo.kullaniciyaGoreGetir(kullaniciAdi.trim());
    }

    public List<Siparis> tumSiparisler() {
        return siparisDepo == null ? List.of() : siparisDepo.tumunuGetir();
    }

    public Siparis durumGuncelle(String siparisId, SiparisDurumu yeniDurum) {
        if (siparisDepo == null) {
            throw new IllegalStateException("SiparisDepo tanimli degil.");
        }
        Objects.requireNonNull(yeniDurum, "Siparis durumu null olamaz.");
        Siparis siparis = siparisDepo.idIleBul(siparisId)
                .orElseThrow(() -> new IllegalArgumentException("Siparis bulunamadi: " + siparisId));
        siparis.setDurum(yeniDurum);
        return siparis;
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

    // Aynı anda stok değiştirilirse tutarsızlık olmasın diye kilitliyoruz
    public synchronized Urun stokGuncelle(String urunId, int yeniStok) {
        if (urunId == null || urunId.isBlank()) {
            throw new IllegalArgumentException("Urun ID bos olamaz.");
        }
        if (yeniStok < 0) {
            throw new IllegalArgumentException("Stok negatif olamaz.");
        }
        Urun urun = urunDepo.idIleBul(urunId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Urun bulunamadi: " + urunId));
        urun.setStokAdedi(yeniStok);
        return urun;
    }

    // Stok ve bakiye aynı anda düşülüp sipariş kaydı açılıyor; çakışma olmasın diye synchronized
    public synchronized String siparisVer(String kullaniciAdi, String urunId, int adet) {
        if (kullaniciAdi == null || kullaniciAdi.isBlank()) {
            throw new IllegalArgumentException("Kullanici adi bos olamaz.");
        }
        if (urunId == null || urunId.isBlank()) {
            throw new IllegalArgumentException("Urun ID bos olamaz.");
        }
        if (adet <= 0) {
            throw new IllegalArgumentException("Adet en az 1 olmalidir.");
        }

        Urun urun = urunDepo.idIleBul(urunId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Urun bulunamadi: " + urunId));

        if (urun.getStokAdedi() < adet) {
            throw new IllegalStateException(
                    "Yetersiz stok (" + urun.getAd() + " kalan: " + urun.getStokAdedi() + ").");
        }

        Kullanici kullanici = kullaniciDepo.kullaniciAdinaGoreBul(kullaniciAdi.trim())
                .orElseThrow(() -> new IllegalArgumentException("Kullanici bulunamadi: " + kullaniciAdi));

        double hamTutar = urun.ucretHesapla(adet);
        double odenecekTutar = hamTutar;

        if (kullanici instanceof Uye uye) {
            odenecekTutar = uye.indirimliTutarHesapla(hamTutar);
            uye.bakiyeDus(odenecekTutar);
        }

        // Ürün ödeme onayı vermezse kullanıcının bakiyesini geri yüklüyoruz
        if (!urun.odemeAl(odenecekTutar)) {
            if (kullanici instanceof Uye uye) {
                uye.bakiyeYukle(odenecekTutar);
            }
            throw new IllegalStateException("Odeme islemi onaylanamadi.");
        }

        urun.setStokAdedi(urun.getStokAdedi() - adet);

        // Sipariş deposu varsa kısa bir UUID ile yeni sipariş kaydını ekliyoruz
        if (siparisDepo != null) {
            String siparisId = "S-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            Siparis siparis = new Siparis(
                    siparisId,
                    kullanici.getKullaniciAdi(),
                    urun.getId(),
                    urun.getAd(),
                    adet,
                    odenecekTutar
            );
            siparisDepo.kaydet(siparis);
        }

        return String.format("%s x%d siparis alindi | Tutar: %.2f TL", urun.getAd(), adet, odenecekTutar);
    }
}