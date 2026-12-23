package com.erdekgc.service;

import com.erdekgc.model.Siparis;
import com.erdekgc.model.Turnuva;
import com.erdekgc.model.enums.SiparisDurumu;
import com.erdekgc.model.enums.TurnuvaDurumu;
import com.erdekgc.repository.SiparisDepo;
import com.erdekgc.repository.TurnuvaDepo;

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

public class VeriKalicilikServisi {
    private static final Pattern NESNE_PATTERN = Pattern.compile("\\{([^}]*)\\}");
    private static final Pattern ALAN_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(\"((?:\\\\.|[^\"\\\\])*)\"|\\[([^\\]]*)\\]|[^,\\r\\n]+)");
    private static final Pattern STRING_PATTERN = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"");

    private final Path veriKlasoru;
    private final SiparisDepo siparisDepo;
    private final TurnuvaDepo turnuvaDepo;

    public VeriKalicilikServisi(Path veriKlasoru, SiparisDepo siparisDepo, TurnuvaDepo turnuvaDepo) {
        this.veriKlasoru = Objects.requireNonNull(veriKlasoru, "Veri klasoru null olamaz.");
        this.siparisDepo = Objects.requireNonNull(siparisDepo, "SiparisDepo null olamaz.");
        this.turnuvaDepo = Objects.requireNonNull(turnuvaDepo, "TurnuvaDepo null olamaz.");
    }

    public synchronized void kaydetHepsi() throws IOException {
        Files.createDirectories(veriKlasoru);
        siparisleriKaydet();
        turnuvalariKaydet();
    }

    public synchronized void yukleHepsi() throws IOException {
        if (!Files.exists(veriKlasoru)) {
            return;
        }
        siparisleriYukle();
        turnuvalariYukle();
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

    private List<Map<String, String>> jsonNesneleriniCoz(String json) {
        List<Map<String, String>> sonuc = new ArrayList<>();
        Matcher nesneMatcher = NESNE_PATTERN.matcher(json);
        while (nesneMatcher.find()) {
            String govde = nesneMatcher.group(1);
            Map<String, String> alanlar = new LinkedHashMap<>();
            Matcher alanMatcher = ALAN_PATTERN.matcher(govde);
            while (alanMatcher.find()) {
                String anahtar = alanMatcher.group(1);
                String deger;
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