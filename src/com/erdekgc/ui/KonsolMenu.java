package com.erdekgc.ui;

import com.erdekgc.network.KomutTipi;
import com.erdekgc.network.MesajPaketi;
import com.erdekgc.network.OyunIstemcisi;

import java.io.IOException;
import java.util.Scanner;

// Kullanıcıyla terminal üzerinden etkileşime girip sunucuya istek gönderen konsol arayüzü
public class KonsolMenu {
    // ANSI Renk Kodlari
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String PURPLE = "\u001B[35m";
    private static final String CYAN = "\u001B[36m";
    private static final String WHITE = "\u001B[37m";

    private final OyunIstemcisi istemci;
    // Bu bayraklar hem ana menü thread'i hem de ağ dinleyici thread tarafından kullanıldığı için volatile
    private volatile String aktifLobiId;
    private volatile String bekleyenLobiId;
    private volatile String sonDavetLobiId;
    private volatile boolean girisBasarili;
    private volatile boolean girisYanitiGeldi;
    private volatile boolean adminMi;

    public KonsolMenu(String host, int port) {
        this.istemci = new OyunIstemcisi(host, port);
        // Sunucudan paket geldiğinde otomatik olarak gelenPaketiYazdir metodu çalışacak
        this.istemci.setPaketDinleyici(this::gelenPaketiYazdir);
    }

    // Bağlantıyı açar, önce giriş/kayıt döngüsünü çalıştırır, başarılıysa ana menüye geçer
    public void baslat() {
        Scanner scanner = new Scanner(System.in);

        try {
            istemci.baglan();
        } catch (IOException e) {
            System.out.println(RED + "Sunucuya baglanilamadi: " + e.getMessage() + RESET);
            return;
        }

        // Giriş yapılana kadar kullanıcıyı başlangıç ekranında tutuyoruz
        String kullaniciAdi = null;
        while (!girisBasarili) {
            System.out.println(CYAN + BOLD + "\n========================================" + RESET);
            System.out.println(CYAN + BOLD + "          ERDEK GAME CENTER             " + RESET);
            System.out.println(CYAN + BOLD + "========================================" + RESET);
            System.out.println("  " + GREEN + "1)" + RESET + " Giris Yap");
            System.out.println("  " + YELLOW + "2)" + RESET + " Kayit Ol");
            System.out.println("  " + RED + "0)" + RESET + " Cikis");
            System.out.print(CYAN + "Seciminiz: " + RESET);
            String baslangicSecim = scanner.nextLine().trim();

            if ("0".equals(baslangicSecim)) {
                istemci.kapat();
                System.out.println(YELLOW + "Baglanti kapatildi. Gorusuruz!" + RESET);
                return;
            } else if ("2".equals(baslangicSecim)) {
                kayitOlEkrani(scanner);
                // Sunucudan kayıt cevabının ekrana düşmesi için kısa bir bekleme
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                continue;
            } else if (!"1".equals(baslangicSecim)) {
                System.out.println(RED + "Gecersiz secim." + RESET);
                continue;
            }

            System.out.print("Kullanici adiniz (orn. furkan): ");
            kullaniciAdi = scanner.nextLine().trim();
            if (kullaniciAdi.isEmpty()) {
                System.out.println(RED + "Kullanici adi bos olamaz." + RESET);
                continue;
            }
            System.out.print("Sifreniz: ");
            String sifre = scanner.nextLine().trim();

            girisYanitiGeldi = false;
            girisBasarili = false;
            istemci.girisYap(kullaniciAdi, sifre);

            // Dinleyici thread'den giriş cevabı gelene kadar en fazla 2 saniye (20 x 100ms) bekliyoruz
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
                System.out.println(RED + "Giris basarisiz. Lutfen tekrar deneyin.\n" + RESET);
            }
        }

        // Giriş başarılı olduktan sonraki ana işlem döngüsü
        boolean calisiyor = true;
        while (calisiyor) {
            menuyuYazdir(kullaniciAdi);
            String secim = scanner.nextLine().trim();

            switch (secim) {
                // --- LOBI & SOHBET ISLEMLERI ---
                case "1" -> istemci.lobileriListele();
                case "2" -> lobiOlusturEkrani(scanner);
                case "3" -> lobiyeKatilEkrani(scanner);
                case "4" -> lobiDavetGonderEkrani(scanner);
                case "5" -> lobiSohbetEkrani(scanner);
                case "6" -> genelSohbetEkrani(scanner);
                case "7" -> lobidenAyrilEkrani();

                // --- MASA ISLEMLERI ---
                case "8" -> istemci.masalariListele();
                case "9" -> masaAcEkrani(scanner);
                case "10" -> masaKapatEkrani(scanner);

                // --- KAFE & SIPARIS ISLEMLERI ---
                case "11" -> istemci.urunleriListele();
                case "12" -> siparisVerEkrani(scanner);
                case "13" -> istemci.siparislerim();

                // --- BAKIYE & PROFIL ISLEMLERI ---
                case "14" -> istemci.bakiyeGor();
                case "15" -> bakiyeYukleEkrani(scanner);
                case "16" -> profilGuncelleEkrani(scanner);
                case "17" -> uyelikGuncelleEkrani(scanner);

                // --- TURNUVA, RANK & DUYURULAR ---
                case "18" -> istemci.turnuvalariListele();
                case "19" -> turnuvayaKatilEkrani(scanner);
                case "20" -> istemci.rankListele();
                case "21" -> istemci.duyurulariListele();

                // --- ADMIN ISLEMLERI ---
                case "22" -> { if (adminKontrol()) kayitOlEkrani(scanner); }
                case "23" -> { if (adminKontrol()) istemci.tumSiparisleriListele(); }
                case "24" -> { if (adminKontrol()) siparisDurumGuncelleEkrani(scanner); }
                case "25" -> { if (adminKontrol()) stokGuncelleEkrani(scanner); }
                case "26" -> { if (adminKontrol()) turnuvaOlusturEkrani(scanner); }
                case "27" -> { if (adminKontrol()) turnuvaDurumGuncelleEkrani(scanner); }
                case "28" -> { if (adminKontrol()) rankPuanGuncelleEkrani(scanner); }
                case "29" -> { if (adminKontrol()) duyuruEkleEkrani(scanner); }
                case "30" -> { if (adminKontrol()) duyuruSilEkrani(scanner); }
                case "31" -> { if (adminKontrol()) istemci.raporGor(); }
                case "32" -> { if (adminKontrol()) masaEkleEkrani(scanner); }

                // --- HIZLI DAVET KABUL & CIKIS ---
                case "k", "K" -> {
                    if (sonDavetLobiId == null || sonDavetLobiId.isBlank()) {
                        System.out.println(YELLOW + "Bekleyen bir lobi davetin yok." + RESET);
                    } else {
                        String hedefId = sonDavetLobiId;
                        sonDavetLobiId = null;
                        bekleyenLobiId = hedefId; // Sunucu onaylarsa aktifLobiId buna eşitlenecek
                        istemci.lobiyeKatil(hedefId);
                    }
                }
                case "0" -> {
                    calisiyor = false;
                    istemci.kapat();
                    System.out.println(YELLOW + "Baglanti kapatildi. Gorusuruz!" + RESET);
                }
                default -> System.out.println(RED + "Gecersiz secim, lutfen tekrar dene." + RESET);
            }
        }
    }

    // Kullanıcının rolüne ve aktif lobi/davet durumuna göre terminal menüsünü çizer
    private void menuyuYazdir(String kullaniciAdi) {
        String lobiDurumu = (aktifLobiId == null) ? (YELLOW + "Yok" + RESET) : (GREEN + aktifLobiId + RESET);
        System.out.println(CYAN + BOLD + "\n============================================================" + RESET);
        System.out.println(CYAN + BOLD + " ERDEK GAME CENTER " + RESET
                + "| Kullanici: " + GREEN + BOLD + kullaniciAdi + RESET
                + " | Aktif Lobi: " + lobiDurumu);
        System.out.println(CYAN + BOLD + "============================================================" + RESET);

        System.out.println(BLUE + BOLD + "\n[ LOBI & SOHBET ]" + RESET);
        System.out.println("  1) Acik Lobileri Listele      5) Lobi Sohbeti");
        System.out.println("  2) Yeni Lobi Olustur          6) Genel Sohbet");
        System.out.println("  3) Lobiye Katil               7) Lobiden Ayril");
        System.out.println("  4) Lobiye Oyuncu Davet Et");

        System.out.println(BLUE + BOLD + "\n[ MASA ISLEMLERI ]" + RESET);
        System.out.println("  8) Masalari Listele           9) Masa Ac                    10) Masa Kapat & Tahsil Et");

        System.out.println(BLUE + BOLD + "\n[ KAFE & SIPARIS ]" + RESET);
        System.out.println(" 11) Kafe Urunlerini Listele   12) Kafe Siparisi Ver          13) Siparislerim");

        System.out.println(BLUE + BOLD + "\n[ BAKIYE & PROFIL ]" + RESET);
        System.out.println(" 14) Bakiye Gor                16) Profil Guncelle");
        System.out.println(" 15) Bakiye Yukle              17) Uyelik Tipi Degistir");

        System.out.println(BLUE + BOLD + "\n[ TURNUVA, RANK & DUYURU ]" + RESET);
        System.out.println(" 18) Turnuvalari Listele       20) Turnuva Rank Listele");
        System.out.println(" 19) Turnuvaya Katil           21) Duyurular / Kampanyalar");

        if (adminMi) {
            System.out.println(PURPLE + BOLD + "\n[ ADMIN ISLEMLERI ]" + RESET);
            System.out.println(" 22) Yeni Uye Kaydi            27) Turnuva Durum Guncelle");
            System.out.println(" 23) Tum Siparisler            28) Rank Puan Guncelle");
            System.out.println(" 24) Siparis Durum Guncelle    29) Duyuru/Kampanya Ekle");
            System.out.println(" 25) Stok Guncelle             30) Duyuru Sil");
            System.out.println(" 26) Turnuva Olustur           31) Gunluk Rapor / Kasa Ozeti");
            System.out.println(" 32) Yeni Masa Ekle");

        }

        if (sonDavetLobiId != null && !sonDavetLobiId.isBlank()) {
            System.out.println(YELLOW + BOLD + "\n  K) Bekleyen Daveti Kabul Et (#" + sonDavetLobiId + ")" + RESET);
        }

        System.out.println(RED + BOLD + "\n  0) Cikis" + RESET);
        System.out.print(CYAN + BOLD + "Seciminiz: " + RESET);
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
            System.out.println(RED + "Kapasite sayisal bir deger olmalidir." + RESET);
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

    private void lobiDavetGonderEkrani(Scanner scanner) {
        String hedefLobiId = aktifLobiId;
        if (hedefLobiId == null || hedefLobiId.isBlank()) {
            System.out.print("Aktif lobin yok. Davet edilecek Lobi ID: ");
            hedefLobiId = scanner.nextLine().trim();
            if (hedefLobiId.isEmpty()) {
                return;
            }
        }
        System.out.print("Davet edilecek aktif kullanici adi: ");
        String hedefKullanici = scanner.nextLine().trim();
        if (!hedefKullanici.isEmpty()) {
            istemci.lobiDavetGonder(hedefKullanici, hedefLobiId);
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
            System.out.println(YELLOW + "Su an aktif bir lobide degilsin." + RESET);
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
            System.out.println(RED + "Kapasite ve odul havuzu sayisal olmalidir." + RESET);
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
        System.out.print("Ad Soyad: ");
        String adSoyad = scanner.nextLine().trim();
        System.out.print("Telefon No: ");
        String telNo = scanner.nextLine().trim();
        System.out.print("Baslangic Bakiyesi (TL): ");
        String bakiyeStr = scanner.nextLine().trim();

        try {
            double bakiye = bakiyeStr.isEmpty() ? 0.0 : Double.parseDouble(bakiyeStr);
            if (!kullaniciAdi.isEmpty() && !sifre.isEmpty()) {
                istemci.kayitOl(kullaniciAdi, sifre, bakiye, adSoyad, telNo);
            } else {
                System.out.println(RED + "Kullanici adi ve sifre bos olamaz." + RESET);
            }
        } catch (NumberFormatException e) {
            System.out.println(RED + "Bakiye sayisal bir deger olmalidir." + RESET);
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

    private void profilGuncelleEkrani(Scanner scanner) {
        System.out.print("Ad Soyad: ");
        String adSoyad = scanner.nextLine().trim();
        System.out.print("Telefon No: ");
        String telNo = scanner.nextLine().trim();
        if (!adSoyad.isEmpty() || !telNo.isEmpty()) {
            istemci.profilGuncelle(adSoyad, telNo);
        } else {
            System.out.println(YELLOW + "En az bir alan doldurmalisiniz." + RESET);
        }
    }

    private void uyelikGuncelleEkrani(Scanner scanner) {
        System.out.print("Yeni Uyelik Tipi (ECO / GOLD / VIP): ");
        String tip = scanner.nextLine().trim().toUpperCase();
        if (!tip.isEmpty()) {
            istemci.uyelikGuncelle(tip);
        }
    }

    private void rankPuanGuncelleEkrani(Scanner scanner) {
        System.out.print("Kullanici Adi (orn. furkan): ");
        String hedefKullanici = scanner.nextLine().trim();
        System.out.print("Eklenecek/Cikarilacak Puan (orn. 25 veya -10): ");
        String puanStr = scanner.nextLine().trim();
        try {
            int puan = Integer.parseInt(puanStr);
            if (!hedefKullanici.isEmpty()) {
                istemci.rankPuanGuncelle(hedefKullanici, puan);
            }
        } catch (NumberFormatException e) {
            System.out.println(RED + "Puan tam sayi olmalidir." + RESET);
        }
    }

    private void duyuruEkleEkrani(Scanner scanner) {
        System.out.print("Duyuru ID (orn. D-2): ");
        String id = scanner.nextLine().trim();
        System.out.print("Baslik: ");
        String baslik = scanner.nextLine().trim();
        System.out.print("Icerik: ");
        String icerik = scanner.nextLine().trim();
        System.out.print("Kampanya mi? (e/h): ");
        String kampanyaStr = scanner.nextLine().trim().toLowerCase();
        boolean kampanyaMi = kampanyaStr.equals("e") || kampanyaStr.equals("evet") || kampanyaStr.equals("true");

        if (!id.isEmpty() && !baslik.isEmpty() && !icerik.isEmpty()) {
            istemci.duyuruEkle(id, baslik, icerik, kampanyaMi);
        } else {
            System.out.println(RED + "ID, baslik ve icerik bos birakilamaz." + RESET);
        }
    }

    private void duyuruSilEkrani(Scanner scanner) {
        System.out.print("Silinecek Duyuru ID (orn. D-1): ");
        String id = scanner.nextLine().trim();
        if (!id.isEmpty()) {
            istemci.duyuruSil(id);
        }
    }

    // İstemci tarafında hızlı yetki kontrolü (asıl güvenlik kontrolü zaten sunucuda da yapılıyor)
    private boolean adminKontrol() {
        if (!adminMi) {
            System.out.println(RED + BOLD + "[YETKI HATASI] " + RESET
                    + RED + "Bu islem sadece ADMIN hesabi ile yapilabilir." + RESET);
            return false;
        }
        return true;
    }

    private void masaEkleEkrani(Scanner scanner) {
        System.out.print("Masa No (orn. 4): ");
        String masaNoStr = scanner.nextLine().trim();
        System.out.print("Masa Tipi (VIP / ECO): ");
        String tip = scanner.nextLine().trim().toUpperCase();
        System.out.print("Saatlik Ucret (TL): ");
        String ucretStr = scanner.nextLine().trim();
        System.out.print("Ekran Karti (orn. RTX 4080): ");
        String ekranKarti = scanner.nextLine().trim();
        System.out.print("Monitor Hz (orn. 240): ");
        String hzStr = scanner.nextLine().trim();

        boolean ozelOda = false;
        if ("VIP".equals(tip)) {
            System.out.print("Ozel Oda mi? (e/h): ");
            String ozelOdaStr = scanner.nextLine().trim().toLowerCase();
            ozelOda = ozelOdaStr.equals("e") || ozelOdaStr.equals("evet") || ozelOdaStr.equals("true");
        }

        try {
            int masaNo = Integer.parseInt(masaNoStr);
            double saatlikUcret = Double.parseDouble(ucretStr);
            int monitorHz = Integer.parseInt(hzStr);
            if (ekranKarti.isEmpty()) {
                System.out.println(RED + "Ekran karti bilgisi bos olamaz." + RESET);
                return;
            }
            istemci.masaEkle(masaNo, tip, saatlikUcret, ekranKarti, monitorHz, ozelOda);
        } catch (NumberFormatException e) {
            System.out.println(RED + "Masa no, saatlik ucret ve monitor Hz sayisal olmalidir." + RESET);
        }
    }

    // Dinleyici thread'den gelen paketleri konsola basarken satırlar karışmasın diye synchronized
    private synchronized void gelenPaketiYazdir(MesajPaketi paket) {
        System.out.println();
        String icerik = paket.getIcerik() == null ? "" : paket.getIcerik();

        // Giriş cevabı geldiğinde bayrakları ve admin bilgisini güncelliyoruz
        if (!girisBasarili) {
            if (paket.getKomut() == KomutTipi.BASARILI && icerik.startsWith("Giris basarili")) {
                girisBasarili = true;
                girisYanitiGeldi = true;
                adminMi = icerik.toUpperCase().contains("ADMIN");
            } else if (paket.getKomut() == KomutTipi.HATA && icerik.toLowerCase().contains("sifre hatali")) {
                girisBasarili = false;
                girisYanitiGeldi = true;
            }
        }

        // Liste tipi cevaplar " ; " ile ayrılmış geldiği için alt alta madde madde yazdırıyoruz
        if (paket.getKomut() == KomutTipi.LOBI_LISTELE
                || paket.getKomut() == KomutTipi.MASA_LISTELE
                || paket.getKomut() == KomutTipi.URUN_LISTELE
                || paket.getKomut() == KomutTipi.SIPARISLERIM
                || paket.getKomut() == KomutTipi.SIPARIS_LISTELE
                || paket.getKomut() == KomutTipi.RANK_LISTELE
                || paket.getKomut() == KomutTipi.DUYURU_LISTELE
                || paket.getKomut() == KomutTipi.TURNUVA_LISTELE) {
            System.out.println(CYAN + BOLD + "[" + paket.getKomut().name() + "]" + RESET);
            for (String satir : icerik.split(" ; ")) {
                System.out.println(WHITE + "  * " + satir + RESET);
            }
            return;
        }

        // Lobi oluşturma/katılma isteği onaylanırsa bekleyen ID'yi aktif lobi yapıyoruz
        if (paket.getKomut() == KomutTipi.BASARILI && bekleyenLobiId != null) {
            aktifLobiId = bekleyenLobiId;
            bekleyenLobiId = null;
        } else if (paket.getKomut() == KomutTipi.HATA) {
            bekleyenLobiId = null;
        }

        // Lobi daveti gelirse ID'yi kaydedip kullanıcıya hızlı kabul ('k') uyarısı gösteriyoruz
        if (paket.getKomut() == KomutTipi.LOBI_DAVET_GONDER) {
            sonDavetLobiId = icerik.trim();
            System.out.println(YELLOW + BOLD + "\n[DAVET] " + paket.getGonderen()
                    + " sizi #" + sonDavetLobiId + " lobisine davet etti!" + RESET);
            System.out.println(YELLOW + "  >> Hemen katilmak icin menude 'k' yazip Enter'a basin." + RESET);
            return;
        }

        String gonderen = (paket.getGonderen() == null || paket.getGonderen().isBlank())
                ? "SISTEM"
                : paket.getGonderen();

        String etiket = gonderen.equalsIgnoreCase(istemci.getKullaniciAdi())
                ? "SEN"
                : paket.getKomut().name();

        String renk = switch (paket.getKomut()) {
            case BASARILI -> GREEN;
            case HATA -> RED;
            default -> CYAN;
        };

        System.out.println(renk + BOLD + "[" + etiket + "] " + RESET
                + gonderen + " -> " + paket.getHedef() + " : " + icerik);
    }

    public static void main(String[] args) {
        new KonsolMenu("localhost", 5555).baslat();
    }
}