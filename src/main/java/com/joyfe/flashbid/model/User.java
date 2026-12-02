package com.joyfe.flashbid.model;

import java.time.LocalDateTime;

public record User(
        Long id,
        String username,
        String email,
        String passwordHash,
        UserRole role,
        String bio,
        String avatarUrl,
        boolean active,
        LocalDateTime createdAt
) {
}
