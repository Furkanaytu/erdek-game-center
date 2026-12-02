package com.erdekgc.contract;

import java.util.List;
import java.util.Optional;

public interface Depo<T extends Kimlikli<ID>, ID> {
    void kaydet(T nesne);
    Optional<T> idIleBul(ID id);
    List<T> tumunuGetir();
    boolean sil(ID id);
}