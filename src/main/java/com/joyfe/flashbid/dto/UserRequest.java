package com.joyfe.flashbid.dto;

// TODO: Añadir validaciones Bean Validation (@NotBlank, @Email) cuando se dé el módulo correspondiente.
public record UserRequest(
        String username,
        String email,
        String password,
        String bio,
        String avatarUrl
) {
}
