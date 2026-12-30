package com.erdekgc.service;

import com.erdekgc.model.GenelSohbetOdasi;
import com.erdekgc.model.Lobi;
import com.erdekgc.model.OyunSohbetOdasi;
import com.erdekgc.model.SohbetOdasi;
import com.erdekgc.network.KomutTipi;
import com.erdekgc.network.MesajPaketi;
import com.erdekgc.repository.LobiDepo;
import com.erdekgc.repository.SohbetOdasiDepo;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

// Genel sohbet odası ve lobi sohbet odalarına gelen mesajları doğrulayıp kaydeden servis
public class SohbetServisi {
    public static final String VARSAYILAN_GENEL_ODA_ID = "genel";

    private final SohbetOdasiDepo sohbetDepo;
    private final LobiDepo lobiDepo;

    public SohbetServisi(SohbetOdasiDepo sohbetDepo, LobiDepo lobiDepo) {
        this.sohbetDepo = Objects.requireNonNull(sohbetDepo, "SohbetOdasiDepo null olamaz.");
        this.lobiDepo = Objects.requireNonNull(lobiDepo, "LobiDepo null olamaz.");

        // Sistem ilk açıldığında "genel" odası yoksa otomatik oluşturuyoruz
        if (!this.sohbetDepo.varMi(VARSAYILAN_GENEL_ODA_ID)) {
            this.sohbetDepo.kaydet(new GenelSohbetOdasi(VARSAYILAN_GENEL_ODA_ID, "Genel Sohbet"));
        }
    }

    public SohbetOdasi genelOdayiGetir() {
        return sohbetDepo.idIleBul(VARSAYILAN_GENEL_ODA_ID)
                .orElseGet(() -> {
                    GenelSohbetOdasi oda = new GenelSohbetOdasi(VARSAYILAN_GENEL_ODA_ID, "Genel Sohbet");
                    sohbetDepo.kaydet(oda);
                    return oda;
                });
    }

    // Önce kayıtlı sohbet odalarına bakar, bulamazsa lobi ID'si olarak arar
    public Optional<SohbetOdasi> odaBul(String odaId) {
        if (odaId == null || odaId.isBlank()) {
            return Optional.empty();
        }
        Optional<SohbetOdasi> kayitliOda = sohbetDepo.idIleBul(odaId.trim());
        if (kayitliOda.isPresent()) {
            return kayitliOda;
        }
        return lobiDepo.idIleBul(odaId.trim()).map(Lobi::getSohbetOdasi);
    }

    public List<SohbetOdasi> tumOdalariGetir() {
        return sohbetDepo.tumunuGetir();
    }

    // Gelen mesaj paketini kontrol edip ilgili odaya yazar ve yayınlanacak SOHBET_AL paketini döner
    public MesajPaketi mesajIsle(MesajPaketi gelenPaket) {
        if (gelenPaket == null) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", "MISAFIR", "Boş mesaj paketi.");
        }

        String gonderen = (gelenPaket.getGonderen() == null || gelenPaket.getGonderen().isBlank())
                ? "MISAFIR"
                : gelenPaket.getGonderen().trim();
        String hedefOdaId = (gelenPaket.getHedef() == null || gelenPaket.getHedef().isBlank())
                ? VARSAYILAN_GENEL_ODA_ID
                : gelenPaket.getHedef().trim();
        String icerik = gelenPaket.getIcerik();

        if (icerik == null || icerik.isBlank()) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", gonderen, "Mesaj içeriği boş olamaz.");
        }

        Optional<SohbetOdasi> hedefOdaOpt = odaBul(hedefOdaId);
        if (hedefOdaOpt.isEmpty()) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", gonderen, "Sohbet odası bulunamadı: " + hedefOdaId);
        }

        // Oda türüne göre kapalı veya kilitli olma durumunu kontrol ediyoruz
        SohbetOdasi hedefOda = hedefOdaOpt.get();
        if (hedefOda instanceof GenelSohbetOdasi genelOda && !genelOda.isAktif()) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", gonderen, "Genel sohbet odası şu an kapalı.");
        }
        if (hedefOda instanceof OyunSohbetOdasi oyunOda && oyunOda.isKilitli()) {
            return new MesajPaketi(KomutTipi.HATA, "SUNUCU", gonderen, "Oyun sohbet odası kilitli.");
        }

        hedefOda.mesajAl(gonderen, icerik.trim());
        return new MesajPaketi(KomutTipi.SOHBET_AL, gonderen, hedefOda.getId(), icerik.trim());
    }

    public List<String> sonMesajlariGetir(String odaId) {
        return odaBul(odaId)
                .map(SohbetOdasi::getGecmisMesajlar)
                .orElseGet(List::of);
    }
}