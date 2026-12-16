package com.erdekgc;

import com.erdekgc.network.KomutTipi;
import com.erdekgc.network.MesajPaketi;
import com.erdekgc.network.OyunIstemcisi;
import com.erdekgc.network.OyunSunucusu;
import com.erdekgc.repository.LobiDepo;
import com.erdekgc.repository.SohbetOdasiDepo;
import com.erdekgc.service.LobiServisi;
import com.erdekgc.service.SohbetServisi;

import java.io.IOException;

public class AgVeLobiTestMain {
    public static void main(String[] args) throws Exception {
        int port = 5555;

        LobiDepo lobiDepo = new LobiDepo();
        SohbetOdasiDepo sohbetDepo = new SohbetOdasiDepo();
        SohbetServisi sohbetServisi = new SohbetServisi(sohbetDepo, lobiDepo);
        LobiServisi lobiServisi = new LobiServisi(lobiDepo);

        OyunSunucusu sunucu = new OyunSunucusu(port, sohbetServisi, lobiServisi);
        Thread sunucuThread = new Thread(() -> {
            try {
                sunucu.baslat();
            } catch (IOException e) {
                System.out.println("Sunucu kapandi: " + e.getMessage());
            }
        });
        sunucuThread.setDaemon(true);
        sunucuThread.start();

        Thread.sleep(200);

        OyunIstemcisi furkan = new OyunIstemcisi("localhost", port);
        furkan.setPaketDinleyici(p -> yazdir("Furkan", p));
        furkan.baglan();
        furkan.girisYap("furkan");

        OyunIstemcisi ahmet = new OyunIstemcisi("localhost", port);
        ahmet.setPaketDinleyici(p -> yazdir("Ahmet", p));
        ahmet.baglan();
        ahmet.girisYap("ahmet");

        Thread.sleep(200);

        // Furkan ag uzerinden dinamik olarak yeni lobi olusturuyor
        furkan.lobiOlustur("lobi-1", "CS2 Turnuva Odasi", "CS2", 4);
        Thread.sleep(200);

        // Ahmet acik lobileri sunucudan listeliyor
        ahmet.lobileriListele();
        Thread.sleep(200);

        // Ahmet lobi-1'e katiliyor
        ahmet.lobiyeKatil("lobi-1");
        Thread.sleep(200);

        // Lobi ici sohbet (sadece lobi-1 uyelerine gider)
        furkan.sohbetGonder("lobi-1", "Selam Ahmet, lobideyiz!");
        Thread.sleep(200);

        // Genel sohbet (bagli herkese gider)
        ahmet.sohbetGonder("genel", "Herkese iyi oyunlar!");
        Thread.sleep(200);

        // Ahmet lobiden ayriliyor
        ahmet.lobidenAyril("lobi-1");
        Thread.sleep(200);

        System.out.println("\n--- Lobi-1 Sohbet Gecmisi ---");
        sohbetServisi.sonMesajlariGetir("lobi-1").forEach(System.out::println);

        System.out.println("\n--- Genel Sohbet Gecmisi ---");
        sohbetServisi.sonMesajlariGetir("genel").forEach(System.out::println);

        Thread.sleep(200);
        furkan.kapat();
        ahmet.kapat();
        sunucu.durdur();
    }

    private static synchronized void yazdir(String alici, MesajPaketi paket) {
        if (paket.getKomut() == KomutTipi.LOBI_LISTELE) {
            System.out.println("[" + alici + " <- LOBI_LISTELE]");
            for (String satir : paket.getIcerik().split(" ; ")) {
                System.out.println("   * " + satir);
            }
            return;
        }

        System.out.println("[" + alici + " <- " + paket.getKomut() + "] "
                + paket.getGonderen() + " -> " + paket.getHedef() + " : " + paket.getIcerik());
    }
}