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
}