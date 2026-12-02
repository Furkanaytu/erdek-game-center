package com.erdekgc.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Optional;
import java.util.function.Consumer;

public class OyunIstemcisi {
    private final String host;
    private final int port;
    private Socket soket;
    private PrintWriter cikis;
    private Consumer<MesajPaketi> paketDinleyici;
    private volatile boolean bagli;

    public OyunIstemcisi(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void setPaketDinleyici(Consumer<MesajPaketi> paketDinleyici) {
        this.paketDinleyici = paketDinleyici;
    }

    public boolean isBagli() {
        return bagli && soket != null && !soket.isClosed();
    }

    public void baglan() throws IOException {
        this.soket = new Socket(host, port);
        this.cikis = new PrintWriter(soket.getOutputStream(), true);
        this.bagli = true;

        Thread dinleyiciThread = new Thread(this::gelenleriDinle);
        dinleyiciThread.setDaemon(true);
        dinleyiciThread.start();
    }

    private void gelenleriDinle() {
        try (BufferedReader giris = new BufferedReader(new InputStreamReader(soket.getInputStream()))) {
            String satir;
            while (bagli && (satir = giris.readLine()) != null) {
                Optional<MesajPaketi> paketOpt = MesajSerilestirici.coz(satir);
                if (paketOpt.isPresent() && paketDinleyici != null) {
                    paketDinleyici.accept(paketOpt.get());
                }
            }
        } catch (IOException e) {
            if (bagli) {
                System.out.println("Sunucu baglantisi kesildi: " + e.getMessage());
            }
        } finally {
            bagli = false;
        }
    }

    public void gonder(MesajPaketi paket) {
        if (!isBagli() || cikis == null || paket == null) {
            return;
        }
        cikis.println(MesajSerilestirici.kodla(paket));
    }

    public void girisYap(String kullaniciAdi) {
        gonder(new MesajPaketi(KomutTipi.GIRIS, kullaniciAdi, "SUNUCU", "giris"));
    }

    public void sohbetGonder(String gonderen, String hedefOda, String mesaj) {
        gonder(new MesajPaketi(KomutTipi.SOHBET_GONDER, gonderen, hedefOda, mesaj));
    }

    public void kapat() {
        bagli = false;
        try {
            if (soket != null && !soket.isClosed()) {
                soket.close();
            }
        } catch (IOException ignored) {
        }
    }
}