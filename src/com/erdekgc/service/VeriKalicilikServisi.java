package com.erdekgc.service;

import com.erdekgc.model.*;
import com.erdekgc.model.enums.MasaDurumu;
import com.erdekgc.model.enums.Rol;
import com.erdekgc.model.enums.SiparisDurumu;
import com.erdekgc.model.enums.TurnuvaDurumu;
import com.erdekgc.model.enums.UyelikTipi;
import com.erdekgc.repository.BilgisayarDepo;
import com.erdekgc.repository.DuyuruDepo;
import com.erdekgc.repository.KullaniciDepo;
import com.erdekgc.repository.SiparisDepo;
import com.erdekgc.repository.TurnuvaDepo;
import com.erdekgc.repository.UrunDepo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ---- BU SINIFI YAPAY ZEKA DESTEGI KULLANARAK YAZDIK. ----

// Harici kütüphane kullanmadan 6 depodaki verileri JSON dosyalarına yazıp okuyan sınıf
public class VeriKalicilikServisi {
    // Basit JSON nesnelerini, alan-değer çiftlerini ve dizi elemanlarını ayıklayan regex kalıpları
    private static final Pattern NESNE_PATTERN = Pattern.compile("\\{([^}]*)\\}");
    private static final Pattern ALAN_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(\"((?:\\\\.|[^\"\\\\])*)\"|\\[([^\\]]*)\\]|[^,\\r\\n]+)");
    private static final Pattern STRING_PATTERN = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"");

    private final Path veriKlasoru;
    private final KullaniciDepo kullaniciDepo;
    private final BilgisayarDepo bilgisayarDepo;
    private final UrunDepo urunDepo;
    private final SiparisDepo siparisDepo;
    private final TurnuvaDepo turnuvaDepo;
    private final DuyuruDepo duyuruDepo;

    public VeriKalicilikServisi(Path veriKlasoru,
                                KullaniciDepo kullaniciDepo,
                                BilgisayarDepo bilgisayarDepo,
                                UrunDepo urunDepo,
                                SiparisDepo siparisDepo,
                                TurnuvaDepo turnuvaDepo,
                                DuyuruDepo duyuruDepo) {
        this.veriKlasoru = Objects.requireNonNull(veriKlasoru, "Veri klasoru null olamaz.");
        this.kullaniciDepo = Objects.requireNonNull(kullaniciDepo, "KullaniciDepo null olamaz.");
        this.bilgisayarDepo = Objects.requireNonNull(bilgisayarDepo, "BilgisayarDepo null olamaz.");
        this.urunDepo = Objects.requireNonNull(urunDepo, "UrunDepo null olamaz.");
        this.siparisDepo = Objects.requireNonNull(siparisDepo, "SiparisDepo null olamaz.");
        this.turnuvaDepo = Objects.requireNonNull(turnuvaDepo, "TurnuvaDepo null olamaz.");
        this.duyuruDepo = Objects.requireNonNull(duyuruDepo, "DuyuruDepo null olamaz.");
    }

    // Eski 6 parametreli cagrilari kirmamak icin overload
    public VeriKalicilikServisi(Path veriKlasoru,
                                KullaniciDepo kullaniciDepo,
                                BilgisayarDepo bilgisayarDepo,
                                UrunDepo urunDepo,
                                SiparisDepo siparisDepo,
                                TurnuvaDepo turnuvaDepo) {
        this(veriKlasoru, kullaniciDepo, bilgisayarDepo, urunDepo, siparisDepo, turnuvaDepo, new DuyuruDepo());
    }

    // Tüm depoları sırayla JSON dosyalarına yazar; aynı anda iki yazma çakışmasın diye synchronized
    public synchronized void kaydetHepsi() throws IOException {
        Files.createDirectories(veriKlasoru);
        kullanicilariKaydet();
        bilgisayarlariKaydet();
        urunleriKaydet();
        siparisleriKaydet();
        turnuvalariKaydet();
        duyurulariKaydet();
    }

    // Veri klasörü varsa tüm JSON dosyalarını okuyup bellekteki depoları doldurur
    public synchronized void yukleHepsi() throws IOException {
        if (!Files.exists(veriKlasoru)) {
            return;
        }
        kullanicilariYukle();
        bilgisayarlariYukle();
        urunleriYukle();
        siparisleriYukle();
        turnuvalariYukle();
        duyurulariYukle();
    }

    // Admin ve Uye alt sınıflarının kendi alanlarını da koruyarak kullanicilar.json dosyasına yazar
    private void kullanicilariKaydet() throws IOException {
        Path dosya = veriKlasoru.resolve("kullanicilar.json");
        List<Kullanici> liste = kullaniciDepo.tumunuGetir();
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < liste.size(); i++) {
            Kullanici k = liste.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(jsonEscape(k.getId())).append("\",\n")
                    .append("    \"kullaniciAdi\": \"").append(jsonEscape(k.getKullaniciAdi())).append("\",\n")
                    .append("    \"sifre\": \"").append(jsonEscape(k.getSifre())).append("\",\n")
                    .append("    \"rol\": \"").append(k.getRol().name()).append("\"");

            if (k instanceof Admin admin) {
                sb.append(",\n    \"unvan\": \"").append(jsonEscape(admin.getUnvan())).append("\"");
            } else if (k instanceof Uye uye) {
                sb.append(",\n    \"uyelikTipi\": \"").append(uye.getUyelikTipi().name()).append("\",\n")
                        .append("    \"bakiye\": ").append(uye.getBakiye()).append(",\n")
                        .append("    \"adSoyad\": \"").append(jsonEscape(uye.getAdSoyad())).append("\",\n")
                        .append("    \"telNo\": \"").append(jsonEscape(uye.getTelNo())).append("\",\n")
                        .append("    \"turnuvaPuani\": ").append(uye.getTurnuvaPuani());
            }

            sb.append("\n  }");
            if (i < liste.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        Files.writeString(dosya, sb.toString(), StandardCharsets.UTF_8);
    }

    // kullanicilar.json dosyasını okuyup rol alanına göre Admin veya Uye nesnesi oluşturur
    private void kullanicilariYukle() throws IOException {
        Path dosya = veriKlasoru.resolve("kullanicilar.json");
        if (!Files.exists(dosya)) {
            return;
        }
        String icerik = Files.readString(dosya, StandardCharsets.UTF_8);
        for (Map<String, String> alanlar : jsonNesneleriniCoz(icerik)) {
            String id = alanlar.get("id");
            String kullaniciAdi = alanlar.get("kullaniciAdi");
            String sifre = alanlar.get("sifre");
            String rolStr = alanlar.get("rol");
            if (id == null || kullaniciAdi == null || sifre == null || rolStr == null) {
                continue;
            }
            Rol rol = Rol.valueOf(rolStr.trim());
            Kullanici k;
            if (rol == Rol.ADMIN) {
                String unvan = alanlar.getOrDefault("unvan", "Yonetici");
                k = new Admin(id, kullaniciAdi, sifre, unvan);
            } else {
                String uyelikTipiStr = alanlar.getOrDefault("uyelikTipi", "ECO").trim();
                UyelikTipi uyelikTipi = UyelikTipi.valueOf(uyelikTipiStr);
                String bakiyeStr = alanlar.get("bakiye");
                double bakiye = (bakiyeStr != null && !bakiyeStr.isBlank())
                        ? Double.parseDouble(bakiyeStr.trim())
                        : 0.0;

                Uye uye = new Uye(id, kullaniciAdi, sifre, uyelikTipi, bakiye);
                uye.setAdSoyad(alanlar.getOrDefault("adSoyad", ""));
                uye.setTelNo(alanlar.getOrDefault("telNo", ""));
                String puanStr = alanlar.get("turnuvaPuani");
                if (puanStr != null && !puanStr.isBlank()) {
                    uye.setTurnuvaPuani(Integer.parseInt(puanStr.trim()));
                }
                k = uye;
            }
            kullaniciDepo.kaydet(k);
        }
    }

    // VipPC ve StandartPC ayrımını "tip" alanıyla koruyarak bilgisayarlar.json'a yazar
    private void bilgisayarlariKaydet() throws IOException {
        Path dosya = veriKlasoru.resolve("bilgisayarlar.json");
        List<Bilgisayar> liste = bilgisayarDepo.tumunuGetir();
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < liste.size(); i++) {
            Bilgisayar b = liste.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(jsonEscape(b.getId())).append("\",\n")
                    .append("    \"masaNo\": ").append(b.getMasaNo()).append(",\n")
                    .append("    \"saatlikUcret\": ").append(b.getSaatlikUcret()).append(",\n")
                    .append("    \"durum\": \"").append(b.getDurum().name()).append("\"");

            if (b instanceof VipPC vip) {
                sb.append(",\n    \"tip\": \"VIP\"")
                        .append(",\n    \"ekranKarti\": \"").append(jsonEscape(vip.getEkranKarti())).append("\"")
                        .append(",\n    \"monitorHz\": ").append(vip.getMonitorHz())
                        .append(",\n    \"ozelOda\": ").append(vip.isOzelOda());
            } else if (b instanceof StandartPC std) {
                sb.append(",\n    \"tip\": \"STANDART\"")
                        .append(",\n    \"ekranKarti\": \"").append(jsonEscape(std.getEkranKarti())).append("\"")
                        .append(",\n    \"monitorHz\": ").append(std.getMonitorHz());
            }

            sb.append("\n  }");
            if (i < liste.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        Files.writeString(dosya, sb.toString(), StandardCharsets.UTF_8);
    }

    private void bilgisayarlariYukle() throws IOException {
        Path dosya = veriKlasoru.resolve("bilgisayarlar.json");
        if (!Files.exists(dosya)) {
            return;
        }
        String icerik = Files.readString(dosya, StandardCharsets.UTF_8);
        for (Map<String, String> alanlar : jsonNesneleriniCoz(icerik)) {
            String id = alanlar.get("id");
            String masaNoStr = alanlar.get("masaNo");
            String ucretStr = alanlar.get("saatlikUcret");
            String durumStr = alanlar.get("durum");
            String tip = alanlar.getOrDefault("tip", "STANDART").trim();
            String ekranKarti = alanlar.getOrDefault("ekranKarti", "RTX 3060");
            String hzStr = alanlar.getOrDefault("monitorHz", "144").trim();

            if (id == null || masaNoStr == null || ucretStr == null) {
                continue;
            }
            int masaNo = Integer.parseInt(masaNoStr.trim());
            double saatlikUcret = Double.parseDouble(ucretStr.trim());
            int monitorHz = Integer.parseInt(hzStr);

            Bilgisayar b;
            if ("VIP".equalsIgnoreCase(tip)) {
                boolean ozelOda = Boolean.parseBoolean(alanlar.getOrDefault("ozelOda", "false").trim());
                b = new VipPC(id, masaNo, saatlikUcret, ekranKarti, monitorHz, ozelOda);
            } else {
                b = new StandartPC(id, masaNo, saatlikUcret, ekranKarti, monitorHz);
            }
            if (durumStr != null && !durumStr.isBlank()) {
                b.setDurum(MasaDurumu.valueOf(durumStr.trim()));
            }
            bilgisayarDepo.kaydet(b);
        }
    }

    // Yiyecek ve Icecek alt türlerinin özel alanlarıyla (sicakServis / hacimMl) kaydeder
    private void urunleriKaydet() throws IOException {
        Path dosya = veriKlasoru.resolve("urunler.json");
        List<Urun> liste = urunDepo.tumunuGetir();
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < liste.size(); i++) {
            Urun u = liste.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(jsonEscape(u.getId())).append("\",\n")
                    .append("    \"ad\": \"").append(jsonEscape(u.getAd())).append("\",\n")
                    .append("    \"kategori\": \"").append(jsonEscape(u.kategoriAdi())).append("\",\n")
                    .append("    \"birimFiyat\": ").append(u.getBirimFiyat()).append(",\n")
                    .append("    \"stokAdedi\": ").append(u.getStokAdedi());

            if (u instanceof Yiyecek yiyecek) {
                sb.append(",\n    \"sicakServis\": ").append(yiyecek.isSicakServis());
            } else if (u instanceof Icecek icecek) {
                sb.append(",\n    \"hacimMl\": ").append(icecek.getHacimMl());
            }

            sb.append("\n  }");
            if (i < liste.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        Files.writeString(dosya, sb.toString(), StandardCharsets.UTF_8);
    }

    private void urunleriYukle() throws IOException {
        Path dosya = veriKlasoru.resolve("urunler.json");
        if (!Files.exists(dosya)) {
            return;
        }
        String icerik = Files.readString(dosya, StandardCharsets.UTF_8);
        for (Map<String, String> alanlar : jsonNesneleriniCoz(icerik)) {
            String id = alanlar.get("id");
            String ad = alanlar.get("ad");
            String kategori = alanlar.get("kategori");
            String fiyatStr = alanlar.get("birimFiyat");
            String stokStr = alanlar.get("stokAdedi");
            if (id == null || ad == null || kategori == null || fiyatStr == null || stokStr == null) {
                continue;
            }
            double birimFiyat = Double.parseDouble(fiyatStr.trim());
            int stokAdedi = Integer.parseInt(stokStr.trim());

            Urun u;
            String kat = kategori.toLowerCase(java.util.Locale.ROOT);
            if (kat.contains("icecek") || kat.contains("içecek")) {
                int hacimMl = Integer.parseInt(alanlar.getOrDefault("hacimMl", "330").trim());
                u = new Icecek(id, ad, birimFiyat, stokAdedi, hacimMl);
            } else {
                boolean sicakServis = Boolean.parseBoolean(
                        alanlar.getOrDefault("sicakServis", "false").trim());
                u = new Yiyecek(id, ad, birimFiyat, stokAdedi, sicakServis);
            }
            urunDepo.kaydet(u);
        }
    }

    private void siparisleriKaydet() throws IOException {
        Path dosya = veriKlasoru.resolve("siparisler.json");
        List<Siparis> liste = siparisDepo.tumunuGetir();
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < liste.size(); i++) {
            Siparis s = liste.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(jsonEscape(s.getId())).append("\",\n")
                    .append("    \"kullaniciAdi\": \"").append(jsonEscape(s.getKullaniciAdi())).append("\",\n")
                    .append("    \"urunId\": \"").append(jsonEscape(s.getUrunId())).append("\",\n")
                    .append("    \"urunAdi\": \"").append(jsonEscape(s.getUrunAdi())).append("\",\n")
                    .append("    \"adet\": ").append(s.getAdet()).append(",\n")
                    .append("    \"tutar\": ").append(s.getTutar()).append(",\n")
                    .append("    \"durum\": \"").append(s.getDurum().name()).append("\"\n")
                    .append("  }");
            if (i < liste.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        Files.writeString(dosya, sb.toString(), StandardCharsets.UTF_8);
    }

    private void siparisleriYukle() throws IOException {
        Path dosya = veriKlasoru.resolve("siparisler.json");
        if (!Files.exists(dosya)) {
            return;
        }
        String icerik = Files.readString(dosya, StandardCharsets.UTF_8);
        for (Map<String, String> alanlar : jsonNesneleriniCoz(icerik)) {
            String id = alanlar.get("id");
            String kullaniciAdi = alanlar.get("kullaniciAdi");
            String urunId = alanlar.get("urunId");
            String urunAdi = alanlar.get("urunAdi");
            String adetStr = alanlar.get("adet");
            String tutarStr = alanlar.get("tutar");
            String durumStr = alanlar.get("durum");
            if (id == null || kullaniciAdi == null || urunId == null || urunAdi == null || adetStr == null || tutarStr == null) {
                continue;
            }
            Siparis siparis = new Siparis(
                    id, kullaniciAdi, urunId, urunAdi,
                    Integer.parseInt(adetStr.trim()),
                    Double.parseDouble(tutarStr.trim()));
            if (durumStr != null && !durumStr.isBlank()) {
                siparis.setDurum(SiparisDurumu.valueOf(durumStr.trim()));
            }
            siparisDepo.kaydet(siparis);
        }
    }

    private void turnuvalariKaydet() throws IOException {
        Path dosya = veriKlasoru.resolve("turnuvalar.json");
        List<Turnuva> liste = turnuvaDepo.tumunuGetir();
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < liste.size(); i++) {
            Turnuva t = liste.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(jsonEscape(t.getId())).append("\",\n")
                    .append("    \"ad\": \"").append(jsonEscape(t.getAd())).append("\",\n")
                    .append("    \"oyunAdi\": \"").append(jsonEscape(t.getOyunAdi())).append("\",\n")
                    .append("    \"maxKatilimci\": ").append(t.getMaxKatilimci()).append(",\n")
                    .append("    \"odulHavuzu\": ").append(t.getOdulHavuzu()).append(",\n")
                    .append("    \"durum\": \"").append(t.getDurum().name()).append("\",\n")
                    .append("    \"katilimcilar\": ").append(jsonDiziYaz(new ArrayList<>(t.getKatilimcilar()))).append("\n")
                    .append("  }");
            if (i < liste.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        Files.writeString(dosya, sb.toString(), StandardCharsets.UTF_8);
    }

    private void turnuvalariYukle() throws IOException {
        Path dosya = veriKlasoru.resolve("turnuvalar.json");
        if (!Files.exists(dosya)) {
            return;
        }
        String icerik = Files.readString(dosya, StandardCharsets.UTF_8);
        for (Map<String, String> alanlar : jsonNesneleriniCoz(icerik)) {
            String id = alanlar.get("id");
            String ad = alanlar.get("ad");
            String oyunAdi = alanlar.get("oyunAdi");
            String maxStr = alanlar.get("maxKatilimci");
            String odulStr = alanlar.get("odulHavuzu");
            String durumStr = alanlar.get("durum");
            String katilimciHam = alanlar.get("katilimcilar");
            if (id == null || ad == null || oyunAdi == null || maxStr == null || odulStr == null) {
                continue;
            }
            Turnuva turnuva = new Turnuva(
                    id, ad, oyunAdi,
                    Integer.parseInt(maxStr.trim()),
                    Double.parseDouble(odulStr.trim()));
            // Katılımcı listesi JSON dizisi olarak geldiği için string regex'i ile tek tek çıkarıyoruz
            if (katilimciHam != null && !katilimciHam.isBlank()) {
                Matcher m = STRING_PATTERN.matcher(katilimciHam);
                while (m.find()) {
                    String k = jsonUnescape(m.group(1)).trim();
                    if (!k.isEmpty()) {
                        turnuva.katilimciEkle(k);
                    }
                }
            }
            if (durumStr != null && !durumStr.isBlank()) {
                turnuva.setDurum(TurnuvaDurumu.valueOf(durumStr.trim()));
            }
            turnuvaDepo.kaydet(turnuva);
        }
    }

    private void duyurulariKaydet() throws IOException {
        Path dosya = veriKlasoru.resolve("duyurular.json");
        List<Duyuru> liste = duyuruDepo.tumunuGetir();
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < liste.size(); i++) {
            Duyuru d = liste.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(jsonEscape(d.getId())).append("\",\n")
                    .append("    \"baslik\": \"").append(jsonEscape(d.getBaslik())).append("\",\n")
                    .append("    \"icerik\": \"").append(jsonEscape(d.getIcerik())).append("\",\n")
                    .append("    \"kampanyaMi\": ").append(d.isKampanyaMi()).append("\n")
                    .append("  }");
            if (i < liste.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        Files.writeString(dosya, sb.toString(), StandardCharsets.UTF_8);
    }

    private void duyurulariYukle() throws IOException {
        Path dosya = veriKlasoru.resolve("duyurular.json");
        if (!Files.exists(dosya)) {
            return;
        }
        String icerik = Files.readString(dosya, StandardCharsets.UTF_8);
        for (Map<String, String> alanlar : jsonNesneleriniCoz(icerik)) {
            String id = alanlar.get("id");
            String baslik = alanlar.get("baslik");
            String metin = alanlar.get("icerik");
            if (id == null || baslik == null || metin == null) {
                continue;
            }
            boolean kampanyaMi = Boolean.parseBoolean(alanlar.getOrDefault("kampanyaMi", "false").trim());
            duyuruDepo.kaydet(new Duyuru(id, baslik, metin, kampanyaMi));
        }
    }

    // JSON dizisi içindeki her { ... } bloğunu anahtar-değer Map'ine çevirir
    private List<Map<String,String>> jsonNesneleriniCoz(String json) {
        List<Map<String,String>> sonuc = new ArrayList<>();
        Matcher nesneMatcher = NESNE_PATTERN.matcher(json);
        while (nesneMatcher.find()) {
            String govde = nesneMatcher.group(1);
            Map<String, String> alanlar = new LinkedHashMap<>();
            Matcher alanMatcher = ALAN_PATTERN.matcher(govde);
            while (alanMatcher.find()) {
                String anahtar = alanMatcher.group(1);
                String deger;
                // Grup 3 string değer, Grup 4 dizi içeriği, diğerleri sayı/boolean
                if (alanMatcher.group(3) != null) {
                    deger = jsonUnescape(alanMatcher.group(3));
                } else if (alanMatcher.group(4) != null) {
                    deger = alanMatcher.group(4);
                } else {
                    deger = alanMatcher.group(2).trim();
                }
                alanlar.put(anahtar, deger);
            }
            if (!alanlar.isEmpty()) {
                sonuc.add(alanlar);
            }
        }
        return sonuc;
    }

    private String jsonDiziYaz(List<String> ogeler) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < ogeler.size(); i++) {
            sb.append("\"").append(jsonEscape(ogeler.get(i))).append("\"");
            if (i < ogeler.size() - 1) {
                sb.append(", ");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    // Özel karakterlerin JSON yapısını bozmaması için kaçış karakteri ekler
    private String jsonEscape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // Dosyadan okurken kaçış karakterlerini tekrar normal haline çevirir
    private String jsonUnescape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }
}