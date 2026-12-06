package com.joyfe.flashbid.dto;

import com.joyfe.flashbid.model.UserRole;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String username,
        String email,
        UserRole role,
        String bio,
        String avatarUrl,
        boolean active,
        BigDecimal balance,
        BigDecimal reservedBalance,
        LocalDateTime createdAt
) {
}
