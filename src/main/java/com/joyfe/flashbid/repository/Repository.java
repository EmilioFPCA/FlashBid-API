package com.joyfe.flashbid.repository;

import java.util.List;
import java.util.Optional;

// TODO: Cuando integremos JPA/Base de datos, estas interfaces extenderán JpaRepository.
public interface Repository<T, ID> {

    T save(T item);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean deleteById(ID id);

    int count();
}
