package com.erdekgc.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Optional;

public class IstemciBaglantisi implements Runnable {
    private final Socket soket;
    private final OyunSunucusu sunucu;
    private PrintWriter cikis;
    private String kullaniciAdi = "MISAFIR";

    public IstemciBaglantisi(Socket soket, OyunSunucusu sunucu) {
        this.soket = soket;
        this.sunucu = sunucu;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void mesajGonder(MesajPaketi paket) {
        if (cikis != null) {
            cikis.println(MesajSerilestirici.kodla(paket));
        }
    }

    @Override
    public void run() {
        try (
                BufferedReader giris = new BufferedReader(new InputStreamReader(soket.getInputStream()));
                PrintWriter yazici = new PrintWriter(soket.getOutputStream(), true)
        ) {
            this.cikis = yazici;
            sunucu.istemciEklendi(this);

            String satir;
            while ((satir = giris.readLine()) != null) {
                Optional<MesajPaketi> paketOpt = MesajSerilestirici.coz(satir);
                if (paketOpt.isEmpty()) {
                    mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kullaniciAdi, "Gecersiz paket formati"));
                    continue;
                }

                MesajPaketi paket = paketOpt.get();
                if (paket.getKomut() == KomutTipi.GIRIS && paket.getGonderen() != null && !paket.getGonderen().isBlank()) {
                    this.kullaniciAdi = paket.getGonderen().trim();
                }

                sunucu.paketAlindi(this, paket);
            }
        } catch (IOException e) {
            System.out.println("Baglanti koptu (" + kullaniciAdi + "): " + e.getMessage());
        } finally {
            sunucu.istemciCikarildi(this);
            kapat();
        }
    }

    private void kapat() {
        try {
            if (!soket.isClosed()) {
                soket.close();
            }
        } catch (IOException ignored) {
        }
    }
}