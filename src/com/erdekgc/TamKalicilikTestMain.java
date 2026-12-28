package com.erdekgc;

import com.erdekgc.model.Admin;
import com.erdekgc.model.Icecek;
import com.erdekgc.model.Kullanici;
import com.erdekgc.model.Siparis;
import com.erdekgc.model.Turnuva;
import com.erdekgc.model.Urun;
import com.erdekgc.model.Uye;
import com.erdekgc.model.Yiyecek;
import com.erdekgc.model.enums.SiparisDurumu;
import com.erdekgc.model.enums.TurnuvaDurumu;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.repository.KullaniciDepo;
import com.erdekgc.repository.SiparisDepo;
import com.erdekgc.repository.TurnuvaDepo;
import com.erdekgc.repository.UrunDepo;
import com.erdekgc.service.VeriKalicilikServisi;

import java.nio.file.Files;
import java.nio.file.Path;

public class TamKalicilikTestMain {
    public static void main(String[] args) throws Exception {
        Path klasor = Path.of("data-test");

        // 1) Dolu depolar olustur
        KullaniciDepo kDepo1 = new KullaniciDepo();
        UrunDepo uDepo1 = new UrunDepo();
        SiparisDepo sDepo1 = new SiparisDepo();
        TurnuvaDepo tDepo1 = new TurnuvaDepo();

        Admin admin = new Admin("K-ADMIN", "admin", "1234", "Bas Yonetici");
        kDepo1.kaydet(admin);

        Uye furkan = new Uye("K-1", "furkan", "1234", UyelikTipi.ECO, 250.5);
        kDepo1.kaydet(furkan);

        Yiyecek tost = new Yiyecek("U-1", "Tost", 68.0, 15, true);
        uDepo1.kaydet(tost);

        Icecek kola = new Icecek("U-2", "Kola", 35.0, 24, 330);
        uDepo1.kaydet(kola);

        Siparis s1 = new Siparis("S-TEST1", "furkan", "U-1", "Tost", 2, 136.0);
        s1.setDurum(SiparisDurumu.HAZIRLANIYOR);
        sDepo1.kaydet(s1);

        Turnuva t1 = new Turnuva("T-TEST1", "Valorant Gece", "Valorant", 4, 3000.0);
        t1.katilimciEkle("furkan");
        t1.setDurum(TurnuvaDurumu.DEVAM_EDIYOR);
        tDepo1.kaydet(t1);

        // 2) JSON olarak diske kaydet
        VeriKalicilikServisi yazici = new VeriKalicilikServisi(klasor, kDepo1, uDepo1, sDepo1, tDepo1);
        yazici.kaydetHepsi();

        System.out.println("=== OLUSTURULAN KULLANICILAR.JSON ===");
        System.out.println(Files.readString(klasor.resolve("kullanicilar.json")));
        System.out.println("=== OLUSTURULAN URUNLER.JSON ===");
        System.out.println(Files.readString(klasor.resolve("urunler.json")));

        // 3) Bos depolara geri yukle
        KullaniciDepo kDepo2 = new KullaniciDepo();
        UrunDepo uDepo2 = new UrunDepo();
        SiparisDepo sDepo2 = new SiparisDepo();
        TurnuvaDepo tDepo2 = new TurnuvaDepo();

        VeriKalicilikServisi okuyucu = new VeriKalicilikServisi(klasor, kDepo2, uDepo2, sDepo2, tDepo2);
        okuyucu.yukleHepsi();

        System.out.println("=== GERI YUKLENEN VERILER ===");
        Kullanici yuklenenAdmin = kDepo2.idIleBul("K-ADMIN").orElseThrow();
        if (yuklenenAdmin instanceof Admin a) {
            System.out.println("Admin: " + a.getKullaniciAdi()
                    + " | Unvan: " + a.getUnvan()
                    + " | Sifre Dogrulama (1234): " + a.sifreDogrula("1234"));
        }

        Kullanici yuklenenFurkan = kDepo2.idIleBul("K-1").orElseThrow();
        if (yuklenenFurkan instanceof Uye u) {
            System.out.println("Uye: " + u.getKullaniciAdi()
                    + " | Tip: " + u.getUyelikTipi()
                    + " | Bakiye: " + u.getBakiye()
                    + " | Sifre Dogrulama (1234): " + u.sifreDogrula("1234"));
        }

        Urun yuklenenYiyecek = uDepo2.idIleBul("U-1").orElseThrow();
        if (yuklenenYiyecek instanceof Yiyecek y) {
            System.out.println("Yiyecek: " + y.getAd()
                    + " | Kategori: " + y.kategoriAdi()
                    + " | Fiyat: " + y.getBirimFiyat()
                    + " | Stok: " + y.getStokAdedi()
                    + " | SicakServis: " + y.isSicakServis());
        }

        Urun yuklenenIcecek = uDepo2.idIleBul("U-2").orElseThrow();
        if (yuklenenIcecek instanceof Icecek i) {
            System.out.println("Icecek: " + i.getAd()
                    + " | Kategori: " + i.kategoriAdi()
                    + " | Fiyat: " + i.getBirimFiyat()
                    + " | Stok: " + i.getStokAdedi()
                    + " | HacimMl: " + i.getHacimMl());
        }

        System.out.println("Siparisler: " + sDepo2.tumunuGetir());
        System.out.println("Turnuvalar: " + tDepo2.tumunuGetir());
        System.out.println("\nTam kalicilik testi basarili.");
    }
}