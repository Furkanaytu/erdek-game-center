package com.erdekgc.network;

import com.erdekgc.model.Lobi;
import com.erdekgc.repository.LobiDepo;
import com.erdekgc.repository.SohbetOdasiDepo;
import com.erdekgc.service.LobiServisi;
import com.erdekgc.service.SohbetServisi;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class OyunSunucusu {
    private final int port;
    private final List<IstemciBaglantisi> bagliIstemciler = new CopyOnWriteArrayList<>();
    private final SohbetServisi sohbetServisi;
    private final LobiServisi lobiServisi;
    private volatile boolean calisiyor;
    private ServerSocket serverSocket;

    public OyunSunucusu(int port) {
        this(port, new SohbetOdasiDepo(), new LobiDepo());
    }

    private OyunSunucusu(int port, SohbetOdasiDepo sohbetDepo, LobiDepo lobiDepo) {
        this(port, new SohbetServisi(sohbetDepo, lobiDepo), new LobiServisi(lobiDepo));
    }

    public OyunSunucusu(int port, SohbetServisi sohbetServisi, LobiServisi lobiServisi) {
        this.port = port;
        this.sohbetServisi = Objects.requireNonNull(sohbetServisi, "SohbetServisi null olamaz.");
        this.lobiServisi = Objects.requireNonNull(lobiServisi, "LobiServisi null olamaz.");
    }

    public SohbetServisi getSohbetServisi() {
        return sohbetServisi;
    }

    public LobiServisi getLobiServisi() {
        return lobiServisi;
    }

    public void baslat() throws IOException {
        serverSocket = new ServerSocket(port);
        calisiyor = true;
        System.out.println("Erdek Game Center sunucusu " + port + " portunda baslatildi.");

        while (calisiyor) {
            try {
                Socket istemciSoketi = serverSocket.accept();
                IstemciBaglantisi baglanti = new IstemciBaglantisi(istemciSoketi, this);
                Thread thread = new Thread(baglanti);
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                if (calisiyor) {
                    System.out.println("Istemci kabul edilirken hata: " + e.getMessage());
                }
            }
        }
    }

    public void durdur() {
        calisiyor = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
    }

    void istemciEklendi(IstemciBaglantisi baglanti) {
        bagliIstemciler.add(baglanti);
    }

    void istemciCikarildi(IstemciBaglantisi baglanti) {
        bagliIstemciler.remove(baglanti);
        String kullanici = baglanti.getKullaniciAdi();
        for (Lobi lobi : lobiServisi.tumLobileriListele()) {
            if (lobi.getOyuncular().contains(kullanici)) {
                MesajPaketi ayrilmaBilgisi = lobiServisi.lobidenAyril(kullanici, lobi.getId());
                if (ayrilmaBilgisi.getKomut() == KomutTipi.BASARILI) {
                    lobiyeYayinla(lobi.getId(), ayrilmaBilgisi);
                }
            }
        }
    }

    public void herkeseYayinla(MesajPaketi paket) {
        for (IstemciBaglantisi istemci : bagliIstemciler) {
            istemci.mesajGonder(paket);
        }
    }

    public void lobiyeYayinla(String lobiId, MesajPaketi paket) {
        Optional<Lobi> lobiOpt = lobiServisi.lobiBul(lobiId);
        if (lobiOpt.isEmpty()) {
            return;
        }
        Set<String> uyeler = lobiOpt.get().getOyuncular();
        for (IstemciBaglantisi istemci : bagliIstemciler) {
            String bagliKullanici = istemci.getKullaniciAdi();
            if(bagliKullanici != null && uyeler.stream().anyMatch(u -> u.equalsIgnoreCase(bagliKullanici.trim()))){
                istemci.mesajGonder(paket);
            }
        }
    }

    public void paketAlindi(IstemciBaglantisi kaynak, MesajPaketi paket) {
        switch (paket.getKomut()) {
            case GIRIS -> kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), "Baglanti basarili"));
            case LOBI_OLUSTUR -> lobiOlusturIsle(kaynak, paket);
            case LOBI_LISTELE -> lobiListeleIsle(kaynak);
            case LOBI_KATIL -> lobiKatilIsle(kaynak, paket);
            case LOBI_AYRIL -> lobiAyrilIsle(kaynak, paket);
            case SOHBET_GONDER -> sohbetIsle(kaynak, paket);
            default -> kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Desteklenmeyen komut: " + paket.getKomut()));
        }
    }

    private void lobiKatilIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        String lobiId = paket.getHedef();
        MesajPaketi yanit = lobiServisi.lobiyeKatil(kaynak.getKullaniciAdi(), lobiId);
        if (yanit.getKomut() == KomutTipi.BASARILI) {
            lobiyeYayinla(lobiId, yanit);
        } else {
            kaynak.mesajGonder(yanit);
        }
    }

    private void lobiAyrilIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        String lobiId = paket.getHedef();
        MesajPaketi yanit = lobiServisi.lobidenAyril(kaynak.getKullaniciAdi(), lobiId);
        kaynak.mesajGonder(yanit);
        if (yanit.getKomut() == KomutTipi.BASARILI) {
            lobiyeYayinla(lobiId, yanit);
        }
    }

    private void sohbetIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        String gonderen = kaynak.getKullaniciAdi();
        String hedefOda = (paket.getHedef() == null || paket.getHedef().isBlank())
                ? SohbetServisi.VARSAYILAN_GENEL_ODA_ID
                : paket.getHedef().trim();

        if (!SohbetServisi.VARSAYILAN_GENEL_ODA_ID.equalsIgnoreCase(hedefOda)) {
            Optional<Lobi> lobiOpt = lobiServisi.lobiBul(hedefOda);
            if (lobiOpt.isPresent() && !lobiOpt.get().getOyuncular().contains(gonderen)) {
                kaynak.mesajGonder(new MesajPaketi(
                        KomutTipi.HATA, "SUNUCU", gonderen, "Bu lobiye uye olmadan mesaj gonderemezsiniz."));
                return;
            }
        }

        MesajPaketi dogrulanmisPaket = new MesajPaketi(
                KomutTipi.SOHBET_GONDER, gonderen, hedefOda, paket.getIcerik());
        MesajPaketi sonuc = sohbetServisi.mesajIsle(dogrulanmisPaket);

        String hedefSonuc = sonuc.getHedef();
        if (sonuc.getKomut() == KomutTipi.HATA) {
            kaynak.mesajGonder(sonuc);
        } else if (SohbetServisi.VARSAYILAN_GENEL_ODA_ID.equalsIgnoreCase(hedefSonuc)) {
            herkeseYayinla(sonuc);
        } else {
            String yayinLobiId = hedefSonuc.startsWith("sohbet-")
                    ? hedefSonuc.substring("sohbet-".length())
                    : hedefSonuc;
            lobiyeYayinla(yayinLobiId, sonuc);
        }
    }
    private void lobiOlusturIsle(IstemciBaglantisi kaynak, MesajPaketi paket) {
        String kurucu = kaynak.getKullaniciAdi();
        String lobiId = paket.getHedef() == null ? "" : paket.getHedef().trim();
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik().trim();

        if (lobiId.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Lobi ID bos olamaz."));
            return;
        }
        if (lobiServisi.lobiBul(lobiId).isPresent()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Bu ID ile zaten bir lobi var: " + lobiId));
            return;
        }

        String[] parcalar = icerik.split(";", 3);
        if (parcalar.length < 3 || parcalar[0].isBlank() || parcalar[1].isBlank()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Gecersiz lobi bilgisi. Format: lobiAdi;oyunAdi;maxOyuncu"));
            return;
        }

        int maxOyuncu;
        try {
            maxOyuncu = Integer.parseInt(parcalar[2].trim());
        } catch (NumberFormatException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, "Kapasite gecerli bir sayi olmalidir."));
            return;
        }

        try {
            Lobi olusturulan = lobiServisi.lobiOlustur(
                    lobiId, parcalar[0].trim(), parcalar[1].trim(), kurucu, maxOyuncu);
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI,
                    kurucu,
                    olusturulan.getId(),
                    "Lobi olusturuldu: " + olusturulan));
        } catch (IllegalArgumentException e) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kurucu, e.getMessage()));
        }
    }

    private void lobiListeleIsle(IstemciBaglantisi kaynak) {
        String alici = kaynak.getKullaniciAdi();
        List<Lobi> acikLobiler = lobiServisi.acikLobileriListele();

        if (acikLobiler.isEmpty()) {
            kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.LOBI_LISTELE, "SUNUCU", alici, "Aktif acik lobi bulunmuyor."));
            return;
        }

        String ozet = acikLobiler.stream()
                .map(l -> "[" + l.getId() + "] " + l.toString() + " - Kurucu: " + l.getKurucuId())
                .collect(Collectors.joining(" ; "));

        kaynak.mesajGonder(new MesajPaketi(
                KomutTipi.LOBI_LISTELE, "SUNUCU", alici, ozet));
    }
}