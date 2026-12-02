package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.User;

import java.util.Optional;

public interface UserRepository extends Repository<User, Long> {

    Long nextId();

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);
}
