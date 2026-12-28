# Erdek Game Center

Java ile gelistirilmis, coklu istemci destekli TCP Socket tabanli internet kafe ve oyun salonu yonetim sistemi.

## Ozellikler
- Client-Server mimari: OyunSunucusu, OyunIstemcisi, IstemciBaglantisi, KomutTipi, MesajPaketi, MesajSerilestirici.
- Rol bazli yetki (RBAC): Admin ve Uye ayrimi; uye girisinde admin menusu gizlenir ve erken yetki kontrolu calisir.
- Renkli ve kategorik konsol: ANSI renk kodlariyla gruplanmis 32 komutluk KonsolMenu.
- Lobi, sohbet ve tek tusla davet: Davet geldiginde menude K + Enter ile aninda katilim.
- Kalicilik: Kapanista data/ altindaki 6 JSON dosyasina otomatik kayit (kullanicilar.json, bilgisayarlar.json, urunler.json, siparisler.json, turnuvalar.json, duyurular.json).
- Demo veriler: data/ bossa DemoVeriYukleyici ilk acilista ornek verileri olusturur.

## Calistirma
1. Java 17+ ve IntelliJ IDEA ile projeyi ac.
2. SunucuMain.java calistir (port: 5555).
3. KonsolMenu.java baslat (localhost:5555).

Demo hesaplar: admin / 1234, furkan / 1234 (ECO, 500 TL), ahmet / 1234 (GOLD, 250 TL).

## Menu Ozeti
- 1-7: Lobi ve Sohbet
- 8-10: Masa Islemleri
- 11-13: Kafe ve Siparis
- 14-17: Bakiye ve Profil
- 18-21: Turnuva, Rank ve Duyuru
- 22-32: Admin Islemleri (yeni masa ekleme dahil)
- K: Bekleyen lobi davetini kabul et | 0: Cikis
