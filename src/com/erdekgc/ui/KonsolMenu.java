package com.erdekgc.ui;

import com.erdekgc.network.KomutTipi;
import com.erdekgc.network.MesajPaketi;
import com.erdekgc.network.OyunIstemcisi;

import java.io.IOException;
import java.util.Scanner;

public class KonsolMenu {
    private final OyunIstemcisi istemci;
    private volatile String aktifLobiId;
    private volatile String bekleyenLobiId;
    private volatile boolean girisBasarili;
    private volatile boolean girisYanitiGeldi;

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

        String kullaniciAdi = null;
        while (!girisBasarili) {
            System.out.println("\n=== ERDEK GAME CENTER ===");
            System.out.println("1) Giris Yap");
            System.out.println("2) Kayit Ol");
            System.out.println("0) Cikis");
            System.out.print("Seciminiz: ");
            String baslangicSecim = scanner.nextLine().trim();

            if ("0".equals(baslangicSecim)) {
                istemci.kapat();
                System.out.println("Baglanti kapatildi. Gorusuruz!");
                return;
            } else if ("2".equals(baslangicSecim)) {
                kayitOlEkrani(scanner);
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                continue;
            } else if (!"1".equals(baslangicSecim)) {
                System.out.println("Gecersiz secim.");
                continue;
            }

            System.out.print("Kullanici adiniz (orn. furkan): ");
            kullaniciAdi = scanner.nextLine().trim();
            if (kullaniciAdi.isEmpty()) {
                System.out.println("Kullanici adi bos olamaz.");
                continue;
            }
            System.out.print("Sifreniz: ");
            String sifre = scanner.nextLine().trim();

            girisYanitiGeldi = false;
            girisBasarili = false;
            istemci.girisYap(kullaniciAdi, sifre);

            int beklemeSayaci = 0;
            while (!girisYanitiGeldi && beklemeSayaci < 20) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                beklemeSayaci++;
            }

            if (!girisBasarili) {
                System.out.println("Giris basarisiz. Lutfen tekrar deneyin.\n");
            }
        }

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
                case "7" -> istemci.masalariListele();
                case "8" -> masaAcEkrani(scanner);
                case "9" -> masaKapatEkrani(scanner);
                case "10" -> istemci.urunleriListele();
                case "11" -> siparisVerEkrani(scanner);
                case "12" -> bakiyeYukleEkrani(scanner);
                case "13" -> istemci.bakiyeGor();
                case "14" -> istemci.siparislerim();
                case "15" -> istemci.turnuvalariListele();
                case "16" -> turnuvaOlusturEkrani(scanner);
                case "17" -> turnuvayaKatilEkrani(scanner);
                case "18" -> kayitOlEkrani(scanner);
                case "19" -> istemci.tumSiparisleriListele();
                case "20" -> siparisDurumGuncelleEkrani(scanner);
                case "21" -> turnuvaDurumGuncelleEkrani(scanner);
                case "22" -> istemci.raporGor();
                case "23" -> stokGuncelleEkrani(scanner);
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
        System.out.println("1) Acik Lobileri Listele   7) Masalari Listele         13) Bakiye Gor");
        System.out.println("2) Yeni Lobi Olustur       8) Masa Ac                   14) Siparislerim");
        System.out.println("3) Lobiye Katil            9) Masa Kapat & Tahsil Et    15) Turnuvalari Listele");
        System.out.println("4) Lobi Sohbeti           10) Kafe Urunlerini Listele  16) Turnuva Olustur (Admin)");
        System.out.println("5) Genel Sohbet           11) Kafe Siparisi Ver        17) Turnuvaya Katil");
        System.out.println("6) Lobiden Ayril          12) Bakiye Yukle             18) Yeni Uye Kaydi (Admin)");
        System.out.println("19) Tum Siparisler (Admin) 20) Siparis Durum Guncelle (Admin) 21) Turnuva Durum Guncelle (Admin)");
        System.out.println("22) Gunluk Rapor / Kasa Ozeti (Admin)  23) Stok Guncelle (Admin)");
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
            bekleyenLobiId = lobiId;
            istemci.lobiOlustur(lobiId, lobiAdi, oyunAdi, maxOyuncu);
        } catch (NumberFormatException e) {
            System.out.println("Kapasite sayisal bir deger olmalidir.");
        }
    }

    private void lobiyeKatilEkrani(Scanner scanner) {
        System.out.print("Katilmak istediginiz Lobi ID: ");
        String lobiId = scanner.nextLine().trim();
        if (!lobiId.isEmpty()) {
            bekleyenLobiId = lobiId;
            istemci.lobiyeKatil(lobiId);
        }
    }

    private void lobiSohbetEkrani(Scanner scanner) {
        String hedefLobiId = aktifLobiId;
        if (hedefLobiId == null || hedefLobiId.isBlank()) {
            System.out.print("Su an aktif lobin yok. Mesaj atilacak Lobi ID gir: ");
            hedefLobiId = scanner.nextLine().trim();
            if (hedefLobiId.isEmpty()) {
                return;
            }
        }
        System.out.print("[" + hedefLobiId + "] Mesajiniz: ");
        String mesaj = scanner.nextLine();
        if (!mesaj.isBlank()) {
            istemci.sohbetGonder(hedefLobiId, mesaj);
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

    private void masaAcEkrani(Scanner scanner) {
        System.out.print("Acilacak Masa No: ");
        String masaNo = scanner.nextLine().trim();
        if (!masaNo.isEmpty()) {
            istemci.masaAc(masaNo);
        }
    }

    private void masaKapatEkrani(Scanner scanner) {
        System.out.print("Kapatilacak Masa No: ");
        String masaNo = scanner.nextLine().trim();
        System.out.print("Gecen Sure (dakika): ");
        String dakika = scanner.nextLine().trim();
        if (!masaNo.isEmpty() && !dakika.isEmpty()) {
            istemci.masaKapat(masaNo, dakika);
        }
    }

    private void siparisVerEkrani(Scanner scanner) {
        System.out.print("Urun ID (orn. U-1): ");
        String urunId = scanner.nextLine().trim();
        System.out.print("Adet: ");
        String adet = scanner.nextLine().trim();
        if (!urunId.isEmpty() && !adet.isEmpty()) {
            istemci.siparisVer(urunId, adet);
        }
    }

    private void bakiyeYukleEkrani(Scanner scanner) {
        System.out.print("Yuklenecek Tutar (TL): ");
        String tutar = scanner.nextLine().trim();
        if (!tutar.isEmpty()) {
            istemci.bakiyeYukle(tutar);
        }
    }

    private void turnuvaOlusturEkrani(Scanner scanner) {
        System.out.print("Turnuva ID (orn. T-1): ");
        String id = scanner.nextLine().trim();
        System.out.print("Turnuva Adi: ");
        String ad = scanner.nextLine().trim();
        System.out.print("Oyun Adi: ");
        String oyunAdi = scanner.nextLine().trim();
        System.out.print("Maksimum Katilimci: ");
        String maxStr = scanner.nextLine().trim();
        System.out.print("Odul Havuzu (TL): ");
        String odulStr = scanner.nextLine().trim();

        try {
            int maxKatilimci = Integer.parseInt(maxStr);
            double odulHavuzu = Double.parseDouble(odulStr);
            if (!id.isEmpty() && !ad.isEmpty() && !oyunAdi.isEmpty()) {
                istemci.turnuvaOlustur(id, ad, oyunAdi, maxKatilimci, odulHavuzu);
            }
        } catch (NumberFormatException e) {
            System.out.println("Kapasite ve odul havuzu sayisal olmalidir.");
        }
    }

    private void turnuvayaKatilEkrani(Scanner scanner) {
        System.out.print("Katilmak istediginiz Turnuva ID: ");
        String turnuvaId = scanner.nextLine().trim();
        if (!turnuvaId.isEmpty()) {
            istemci.turnuvayaKatil(turnuvaId);
        }
    }

    private void siparisDurumGuncelleEkrani(Scanner scanner) {
        System.out.print("Siparis ID (orn. S-...): ");
        String siparisId = scanner.nextLine().trim();
        System.out.print("Yeni Durum (BEKLIYOR / HAZIRLANIYOR / TESLIM_EDILDI / IPTAL): ");
        String yeniDurum = scanner.nextLine().trim().toUpperCase();
        if (!siparisId.isEmpty() && !yeniDurum.isEmpty()) {
            istemci.siparisDurumGuncelle(siparisId, yeniDurum);
        }
    }

    private void turnuvaDurumGuncelleEkrani(Scanner scanner) {
        System.out.print("Turnuva ID (orn. T-1): ");
        String turnuvaId = scanner.nextLine().trim();
        System.out.print("Yeni Durum (KAYIT_ACIK / DEVAM_EDIYOR / TAMAMLANDI / IPTAL): ");
        String yeniDurum = scanner.nextLine().trim().toUpperCase();
        if (!turnuvaId.isEmpty() && !yeniDurum.isEmpty()) {
            istemci.turnuvaDurumGuncelle(turnuvaId, yeniDurum);
        }
    }

    private void kayitOlEkrani(Scanner scanner) {
        System.out.print("Yeni Kullanici Adi: ");
        String kullaniciAdi = scanner.nextLine().trim();
        System.out.print("Sifre: ");
        String sifre = scanner.nextLine().trim();
        System.out.print("Baslangic Bakiyesi (TL): ");
        String bakiyeStr = scanner.nextLine().trim();

        try {
            double bakiye = bakiyeStr.isEmpty() ? 0.0 : Double.parseDouble(bakiyeStr);
            if (!kullaniciAdi.isEmpty() && !sifre.isEmpty()) {
                istemci.kayitOl(kullaniciAdi, sifre, bakiye);
            }
        } catch (NumberFormatException e) {
            System.out.println("Bakiye sayisal bir deger olmalidir.");
        }
    }

    private void stokGuncelleEkrani(Scanner scanner) {
        System.out.print("Urun ID (orn. U-1): ");
        String urunId = scanner.nextLine().trim();
        System.out.print("Yeni Stok Adedi: ");
        String stokStr = scanner.nextLine().trim();
        if (!urunId.isEmpty() && !stokStr.isEmpty()) {
            istemci.stokGuncelle(urunId, stokStr);
        }
    }

    private synchronized void gelenPaketiYazdir(MesajPaketi paket) {
        System.out.println();
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik();

        if (!girisBasarili) {
            if (paket.getKomut() == KomutTipi.BASARILI && icerik.startsWith("Giris basarili")) {
                girisBasarili = true;
                girisYanitiGeldi = true;
            } else if (paket.getKomut() == KomutTipi.HATA && icerik.toLowerCase().contains("sifre hatali")) {
                girisBasarili = false;
                girisYanitiGeldi = true;
            }
        }

        if (paket.getKomut() == KomutTipi.LOBI_LISTELE
                || paket.getKomut() == KomutTipi.MASA_LISTELE
                || paket.getKomut() == KomutTipi.URUN_LISTELE
                || paket.getKomut() == KomutTipi.SIPARISLERIM
                || paket.getKomut() == KomutTipi.SIPARIS_LISTELE
                || paket.getKomut() == KomutTipi.TURNUVA_LISTELE) {
            System.out.println("[" + paket.getKomut().name() + "]");
            for (String satir : icerik.split(" ; ")) {
                System.out.println("  * " + satir);
            }
            return;
        }

        if (paket.getKomut() == KomutTipi.BASARILI && bekleyenLobiId != null) {
            aktifLobiId = bekleyenLobiId;
            bekleyenLobiId = null;
        } else if (paket.getKomut() == KomutTipi.HATA) {
            bekleyenLobiId = null;
        }

        String gonderen = (paket.getGonderen() == null || paket.getGonderen().isBlank())
                ? "SISTEM"
                : paket.getGonderen();

        String etiket = gonderen.equalsIgnoreCase(istemci.getKullaniciAdi())
                ? "SEN"
                : paket.getKomut().name();

        System.out.println("[" + etiket + "] "
                + gonderen + " -> " + paket.getHedef() + " : " + icerik);
    }

    public static void main(String[] args) {
        new KonsolMenu("localhost", 5555).baslat();
    }
}