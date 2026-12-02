package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.Category;

import java.util.Optional;

public interface CategoryRepository extends Repository<Category, Long> {

    Long nextId();

    Optional<Category> findByNameIgnoreCase(String name);
}
