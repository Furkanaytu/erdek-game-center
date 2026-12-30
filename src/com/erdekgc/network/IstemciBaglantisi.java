package com.erdekgc.network;

import com.erdekgc.model.enums.Rol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Optional;

// Sunucuya bağlanan her istemci için ayrı bir thread'de çalışan sınıf
public class IstemciBaglantisi implements Runnable {
    private final Socket soket;
    private final OyunSunucusu sunucu;
    private PrintWriter cikis;
    private String kullaniciAdi = "MISAFIR"; // Giriş yapılana kadar varsayılan isim
    private Rol rol;
    private boolean girisYapildi;

    public IstemciBaglantisi(Socket soket, OyunSunucusu sunucu) {
        this.soket = soket;
        this.sunucu = sunucu;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void setKullaniciAdi(String kullaniciAdi) {
        if (kullaniciAdi != null && !kullaniciAdi.isBlank()) {
            this.kullaniciAdi = kullaniciAdi.trim();
        }
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public boolean isGirisYapildi() {
        return girisYapildi;
    }

    public void setGirisYapildi(boolean girisYapildi) {
        this.girisYapildi = girisYapildi;
    }

    // Paketi string formatına çevirip bu istemciye yollar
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

            // İstemciden gelen satırları bağlantı kopana kadar dinler
            String satir;
            while ((satir = giris.readLine()) != null) {
                Optional<MesajPaketi> paketOpt = MesajSerilestirici.coz(satir);
                if (paketOpt.isEmpty()) {
                    // Format bozuksa istemciye hata dönüp döngüye devam ediyoruz
                    mesajGonder(new MesajPaketi(KomutTipi.HATA, "SUNUCU", kullaniciAdi, "Gecersiz paket formati"));
                    continue;
                }

                MesajPaketi paket = paketOpt.get();
                sunucu.paketAlindi(this, paket);
            }
        } catch (IOException e) {
            System.out.println("Baglanti koptu (" + kullaniciAdi + "): " + e.getMessage());
        } finally {
            // Hata olsa da olmasa da istemciyi listeden çıkarıp soketi kapatıyoruz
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