package com.erdekgc.repository;

import com.erdekgc.model.Bilgisayar;
import com.erdekgc.model.enums.MasaDurumu;
import java.util.List;
import java.util.Optional;

public class BilgisayarDepo extends BellekteDepo<Bilgisayar, String> {
    public Optional<Bilgisayar> masaNoIleBul(int masaNo) {
        return filtrele(b -> b.getMasaNo() == masaNo)
                .stream()
                .findFirst();
    }

    public List<Bilgisayar> durumaGoreGetir(MasaDurumu durum) {
        if (durum == null) {
            return List.of();
        }
        return filtrele(b -> b.getDurum() == durum);
    }
}