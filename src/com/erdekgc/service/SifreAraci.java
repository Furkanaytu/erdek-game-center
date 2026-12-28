package com.erdekgc.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class SifreAraci {
    private SifreAraci() {
    }

    public static String sha256(String metin) {
        if (metin == null) {
            return "";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] ozet = md.digest(metin.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : ozet) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 bulunamadi.", e);
        }
    }

    public static boolean hashlenmisMi(String deger) {
        return deger != null && deger.matches("[0-9a-f]{64}");
    }
}