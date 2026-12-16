package com.erdekgc.ui;

import com.erdekgc.network.KomutTipi;
import com.erdekgc.network.MesajPaketi;
import com.erdekgc.network.OyunIstemcisi;

import java.io.IOException;
import java.util.Scanner;

public class KonsolMenu {
    private final OyunIstemcisi istemci;
    private volatile String aktifLobiId;

    public KonsolMenu(String host, int port) {
        this.istemci = new OyunIstemcisi(host, port);
        this.istemci.setPaketDinleyici(this::gelenPaketiYazdir);
    }

    public void baslat() {
        Scanner scanner = new Scanner(System.in);

        try {
            istemci.baglan();
        } catch (IOException e) {
            System.out.println("Sunucuya baglanilamadi: " + e.getMessage());
            return;
        }

        System.out.print("Kullanici adiniz: ");
        String kullaniciAdi = scanner.nextLine().trim();
        if (kullaniciAdi.isEmpty()) {
            kullaniciAdi = "misafir";
        }
        istemci.girisYap(kullaniciAdi);

        boolean calisiyor = true;
        while (calisiyor) {
            menuyuYazdir(kullaniciAdi);
            String secim = scanner.nextLine().trim();

            switch (secim) {
                case "1" -> istemci.lobileriListele();
                case "2" -> lobiOlusturEkrani(scanner);
                case "3" -> lobiyeKatilEkrani(scanner);
                case "4" -> lobiSohbetEkrani(scanner);
                case "5" -> genelSohbetEkrani(scanner);
                case "6" -> lobidenAyrilEkrani();
                case "0" -> {
                    calisiyor = false;
                    istemci.kapat();
                    System.out.println("Baglanti kapatildi. Gorusuruz!");
                }
                default -> System.out.println("Gecersiz secim, lutfen tekrar dene.");
            }
        }
    }

    private void menuyuYazdir(String kullaniciAdi) {
        String lobiDurumu = (aktifLobiId == null) ? "Yok" : aktifLobiId;
        System.out.println("\n--- ERDEK GAME CENTER | Kullanici: " + kullaniciAdi + " | Aktif Lobi: " + lobiDurumu + " ---");
        System.out.println("1) Acik Lobileri Listele");
        System.out.println("2) Yeni Lobi Olustur");
        System.out.println("3) Lobiye Katil");
        System.out.println("4) Lobi Sohbetine Mesaj Gonder");
        System.out.println("5) Genel Sohbete Mesaj Gonder");
        System.out.println("6) Aktif Lobiden Ayril");
        System.out.println("0) Cikis");
        System.out.print("Seciminiz: ");
    }

    private void lobiOlusturEkrani(Scanner scanner) {
        System.out.print("Lobi ID (orn. lobi-1): ");
        String lobiId = scanner.nextLine().trim();

        System.out.print("Lobi Adi: ");
        String lobiAdi = scanner.nextLine().trim();

        System.out.print("Oyun Adi: ");
        String oyunAdi = scanner.nextLine().trim();

        System.out.print("Maksimum Oyuncu Sayisi: ");
        String kapasiteStr = scanner.nextLine().trim();

        try {
            int maxOyuncu = Integer.parseInt(kapasiteStr);
            istemci.lobiOlustur(lobiId, lobiAdi, oyunAdi, maxOyuncu);
            this.aktifLobiId = lobiId;
        } catch (NumberFormatException e) {
            System.out.println("Kapasite sayisal bir deger olmalidir.");
        }
    }

    private void lobiyeKatilEkrani(Scanner scanner) {
        System.out.print("Katilmak istediginiz Lobi ID: ");
        String lobiId = scanner.nextLine().trim();
        if (!lobiId.isEmpty()) {
            istemci.lobiyeKatil(lobiId);
            this.aktifLobiId = lobiId;
        }
    }

    private void lobiSohbetEkrani(Scanner scanner) {
        if (aktifLobiId == null || aktifLobiId.isBlank()) {
            System.out.print("Su an aktif lobin yok. Mesaj atilacak Lobi ID gir: ");
            String hedefId = scanner.nextLine().trim();
            if (hedefId.isEmpty()) {
                return;
            }
            aktifLobiId = hedefId;
        }
        System.out.print("[" + aktifLobiId + "] Mesajiniz: ");
        String mesaj = scanner.nextLine();
        if (!mesaj.isBlank()) {
            istemci.sohbetGonder(aktifLobiId, mesaj);
        }
    }

    private void genelSohbetEkrani(Scanner scanner) {
        System.out.print("[GENEL] Mesajiniz: ");
        String mesaj = scanner.nextLine();
        if (!mesaj.isBlank()) {
            istemci.sohbetGonder("genel", mesaj);
        }
    }

    private void lobidenAyrilEkrani() {
        if (aktifLobiId == null || aktifLobiId.isBlank()) {
            System.out.println("Su an aktif bir lobide degilsin.");
            return;
        }
        istemci.lobidenAyril(aktifLobiId);
        aktifLobiId = null;
    }

    private synchronized void gelenPaketiYazdir(MesajPaketi paket) {
        System.out.println();
        if (paket.getKomut() == KomutTipi.LOBI_LISTELE) {
            System.out.println("[LOBI LISTESI]");
            for (String satir : paket.getIcerik().split(" ; ")) {
                System.out.println("  * " + satir);
            }
            return;
        }

        String gonderen = (paket.getGonderen() == null || paket.getGonderen().isBlank())
                ? "SISTEM"
                : paket.getGonderen();

        String etiket = gonderen.equalsIgnoreCase(istemci.getKullaniciAdi())
                ? "SEN"
                : paket.getKomut().name();

        System.out.println("[" + etiket + "] "
                + gonderen + " -> " + paket.getHedef() + " : " + paket.getIcerik());
    }

    public static void main(String[] args) {
        new KonsolMenu("localhost", 5555).baslat();
    }
}