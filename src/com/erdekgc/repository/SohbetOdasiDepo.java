package com.erdekgc.repository;

import com.erdekgc.model.SohbetOdasi;
import com.erdekgc.model.enums.OdaTipi;

import java.util.List;

public class SohbetOdasiDepo extends BellekteDepo<SohbetOdasi, String> {

    public List<SohbetOdasi> tipeGoreGetir(OdaTipi tip) {
        if (tip == null) {
            return List.of();
        }
        return filtrele(oda -> oda.getTip() == tip);
    }
}