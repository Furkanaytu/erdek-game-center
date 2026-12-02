package com.erdekgc.network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class OyunSunucusu {
    private final int port;
    private final List<IstemciBaglantisi> bagliIstemciler = new CopyOnWriteArrayList<>();
    private volatile boolean calisiyor;
    private ServerSocket serverSocket;

    public OyunSunucusu(int port) {
        this.port = port;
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
    }

    public void herkeseYayinla(MesajPaketi paket) {
        for (IstemciBaglantisi istemci : bagliIstemciler) {
            istemci.mesajGonder(paket);
        }
    }

    public void paketAlindi(IstemciBaglantisi kaynak, MesajPaketi paket) {
        switch (paket.getKomut()) {
            case GIRIS -> kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.BASARILI, "SUNUCU", kaynak.getKullaniciAdi(), "Baglanti basarili"));
            case SOHBET_GONDER -> herkeseYayinla(new MesajPaketi(
                    KomutTipi.SOHBET_AL, kaynak.getKullaniciAdi(), paket.getHedef(), paket.getIcerik()));
            default -> kaynak.mesajGonder(new MesajPaketi(
                    KomutTipi.HATA, "SUNUCU", kaynak.getKullaniciAdi(), "Desteklenmeyen komut: " + paket.getKomut()));
        }
    }
}