package com.erdekgc.service;

import com.erdekgc.model.Lobi;
import com.erdekgc.model.enums.LobiDurumu;
import com.erdekgc.network.KomutTipi;
import com.erdekgc.network.MesajPaketi;
import com.erdekgc.repository.LobiDepo;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

// Oyun lobilerinin oluşturulması, listelenmesi ve giriş-çıkış kontrollerini yapan servis
public class LobiServisi {
    private final LobiDepo lobiDepo;

    public LobiServisi(LobiDepo lobiDepo) {
        this.lobiDepo = Objects.requireNonNull(lobiDepo, "LobiDepo null olamaz.");
    }

    public Lobi lobiOlustur(String lobiId, String lobiAdi, String oyunAdi, String kurucuId, int maxOyuncu) {
        Lobi yeniLobi = new Lobi(lobiId, lobiAdi, oyunAdi, kurucuId, maxOyuncu);
        lobiDepo.kaydet(yeniLobi);
        return yeniLobi;
    }

    public Optional<Lobi> lobiBul(String lobiId) {
        if (lobiId == null || lobiId.isBlank()) {
            return Optional.empty();
        }
        return lobiDepo.idIleBul(lobiId.trim());
    }

    public List<Lobi> acikLobileriListele() {
        return lobiDepo.acikLobileriGetir();
    }

    public List<Lobi> tumLobileriListele() {
        return lobiDepo.tumunuGetir();
    }

    // Lobi durumunu ve kapasiteyi kontrol edip oyuncuyu odaya ekler, sonucu MesajPaketi olarak döner
    public MesajPaketi lobiyeKatil(String kullaniciId, String lobiId) {
        String oyuncu = (kullaniciId == null || kullaniciId.isBlank()) ? "MISAFIR" : kullaniciId.trim();
        Optional<Lobi> lobiOpt = lobiBul(lobiId);
        if (lobiOpt.isEmpty()) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", oyuncu, "Lobi bulunamadı: " + lobiId);
        }

        Lobi lobi = lobiOpt.get();
        if (lobi.getDurum() == LobiDurumu.OYUNDA) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", oyuncu, "Oyun başladığı için lobiye girilemez.");
        }
        if (lobi.getDurum() == LobiDurumu.KAPALI) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", oyuncu, "Lobi kapalı.");
        }

        // Kapasite ve tekrar katılım kontrolü Lobi modelinin içinde yapılıyor
        boolean katildi = lobi.oyuncuKatil(oyuncu);
        if (!katildi) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", oyuncu, "Lobi dolu veya katılıma uygun değil.");
        }

        return new MesajPaketi(KomutTipi.BASARILI, oyuncu, lobi.getId(),
                oyuncu + " lobiye katildi (" + lobi.getOyuncular().size() + "/" + lobi.getMaxOyuncu() + ")");
    }

    // Oyuncuyu lobiden çıkarır. Eğer o lobide değilse hata paketi döner
    public MesajPaketi lobidenAyril(String kullaniciId, String lobiId) {
        String oyuncu = (kullaniciId == null || kullaniciId.isBlank()) ? "MISAFIR" : kullaniciId.trim();
        Optional<Lobi> lobiOpt = lobiBul(lobiId);
        if (lobiOpt.isEmpty()) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", oyuncu, "Lobi bulunamadı: " + lobiId);
        }

        Lobi lobi = lobiOpt.get();
        boolean ayrildi = lobi.oyuncuAyril(oyuncu);
        if (!ayrildi) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", oyuncu, "Kullanıcı bu lobide değil.");
        }

        return new MesajPaketi(KomutTipi.BASARILI, oyuncu, lobi.getId(),
                oyuncu + " lobiden ayrıldı.");
    }
}