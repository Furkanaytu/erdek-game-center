package com.erdekgc;

import com.erdekgc.network.OyunSunucusu;

import java.io.IOException;

public class SunucuMain {
    public static void main(String[] args) {
        int port = 5555;
        OyunSunucusu sunucu = new OyunSunucusu(port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nSunucu kapatiliyor...");
            sunucu.durdur();
        }));

        try {
            sunucu.baslat();
        } catch (IOException e) {
            System.out.println("Sunucu baslatilamadi: " + e.getMessage());
        }
    }
}