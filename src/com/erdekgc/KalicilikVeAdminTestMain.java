package com.erdekgc;

import com.erdekgc.model.Siparis;
import com.erdekgc.model.Turnuva;
import com.erdekgc.model.enums.SiparisDurumu;
import com.erdekgc.model.enums.TurnuvaDurumu;
import com.erdekgc.repository.SiparisDepo;
import com.erdekgc.repository.TurnuvaDepo;
import com.erdekgc.service.VeriKalicilikServisi;

import java.nio.file.Files;
import java.nio.file.Path;

public class KalicilikVeAdminTestMain {
    public static void main(String[] args) throws Exception {
        Path klasor = Path.of("data-test");

        SiparisDepo sDepo1 = new SiparisDepo();
        TurnuvaDepo tDepo1 = new TurnuvaDepo();

        Siparis s1 = new Siparis("S-TEST1", "furkan", "U-1", "Tost", 2, 136.0);
        s1.setDurum(SiparisDurumu.HAZIRLANIYOR);
        sDepo1.kaydet(s1);

        Turnuva t1 = new Turnuva("T-TEST1", "Valorant Gece", "Valorant", 4, 3000.0);
        t1.katilimciEkle("furkan");
        t1.katilimciEkle("ahmet");
        t1.setDurum(TurnuvaDurumu.DEVAM_EDIYOR);
        tDepo1.kaydet(t1);

        VeriKalicilikServisi yazici = new VeriKalicilikServisi(klasor, sDepo1, tDepo1);
        yazici.kaydetHepsi();

        System.out.println("=== OLUSTURULAN JSON DOSYALARI ===");
        System.out.println(Files.readString(klasor.resolve("siparisler.json")));
        System.out.println(Files.readString(klasor.resolve("turnuvalar.json")));

        // Bos depolara geri yukle
        SiparisDepo sDepo2 = new SiparisDepo();
        TurnuvaDepo tDepo2 = new TurnuvaDepo();
        VeriKalicilikServisi okuyucu = new VeriKalicilikServisi(klasor, sDepo2, tDepo2);
        okuyucu.yukleHepsi();

        System.out.println("=== GERI YUKLENEN VERILER ===");
        System.out.println("Siparisler: " + sDepo2.tumunuGetir());
        System.out.println("Turnuvalar: " + tDepo2.tumunuGetir());
        System.out.println("Turnuva katilimcilar: " + tDepo2.idIleBul("T-TEST1").orElseThrow().getKatilimcilar());
    }
}