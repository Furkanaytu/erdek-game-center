package com.erdekgc.model;

import com.erdekgc.contract.Kimlikli;
import com.erdekgc.model.enums.SiparisDurumu;

import java.time.LocalDateTime;
import java.util.Objects;

public class Siparis implements Kimlikli<String> {
    private final String id;
    private final String kullaniciAdi;
    private final String urunId;
    private final String urunAdi;
    private final int adet;
    private final double tutar;
    private final LocalDateTime olusturulmaZamani;
    private SiparisDurumu durum;

    public Siparis(String id,
                   String kullaniciAdi,
                   String urunId,
                   String urunAdi,
                   int adet,
                   double tutar) {
        this.id = Objects.requireNonNull(id, "Siparis ID null olamaz.");
        this.kullaniciAdi = Objects.requireNonNull(kullaniciAdi, "Kullanici adi null olamaz.");
        this.urunId = Objects.requireNonNull(urunId, "Urun ID null olamaz.");
        this.urunAdi = Objects.requireNonNull(urunAdi, "Urun adi null olamaz.");
        if (adet <= 0) {
            throw new IllegalArgumentException("Adet en az 1 olmalidir.");
        }
        this.adet = adet;
        this.tutar = tutar;
        this.olusturulmaZamani = LocalDateTime.now();
        this.durum = SiparisDurumu.BEKLIYOR;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public String getUrunId() {
        return urunId;
    }

    public String getUrunAdi() {
        return urunAdi;
    }

    public int getAdet() {
        return adet;
    }

    public double getTutar() {
        return tutar;
    }

    public LocalDateTime getOlusturulmaZamani() {
        return olusturulmaZamani;
    }

    public SiparisDurumu getDurum() {
        return durum;
    }

    public void setDurum(SiparisDurumu durum) {
        this.durum = Objects.requireNonNull(durum, "Siparis durumu null olamaz.");
    }

    @Override
    public String toString() {
        return String.format("[%s] %s -> %s x%d (%.2f TL) [%s]",
                id, kullaniciAdi, urunAdi, adet, tutar, durum);
    }
}