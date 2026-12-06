package com.joyfe.flashbid.dto;

public record AuthResponse(
        String token,
        UserResponse user
) {
}
