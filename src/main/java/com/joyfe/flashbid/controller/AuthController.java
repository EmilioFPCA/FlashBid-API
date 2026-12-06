package com.joyfe.flashbid.controller;

import com.joyfe.flashbid.dto.AuthResponse;
import com.joyfe.flashbid.dto.LoginRequest;
import com.joyfe.flashbid.dto.UserRequest;
import com.joyfe.flashbid.dto.UserResponse;
import com.joyfe.flashbid.exception.InvalidOperationException;
import com.joyfe.flashbid.mapper.UserMapper;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.repository.UserRepository;
import com.joyfe.flashbid.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final UserService userService;
    private final UserMapper userMapper;

    public AuthController(
            UserRepository userRepository,
            UserService userService,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        if (request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new InvalidOperationException("Debes introducir email y contraseña");
        }

        User user = userRepository.findByEmail(request.email().trim())
                .orElseThrow(() -> new InvalidOperationException("Email o contraseña incorrectos"));

        if (!user.isActive()) {
            throw new InvalidOperationException("Esta cuenta está desactivada");
        }

        // TODO: Sustituir por PasswordEncoder (BCrypt) y JwtService al activar Spring Security.
        if (!request.password().equals(user.getPasswordHash())) {
            throw new InvalidOperationException("Email o contraseña incorrectos");
        }

        String token = "session-" + user.getId() + "-" + UUID.randomUUID();
        return ResponseEntity.ok(new AuthResponse(token, userMapper.toResponse(user)));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody UserRequest request) {
        if (request.password() == null || request.password().length() < 4) {
            throw new InvalidOperationException("La contraseña debe tener al menos 4 caracteres");
        }

        UserResponse created = userService.create(request);
        String token = "session-" + created.id() + "-" + UUID.randomUUID();
        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(token, created));
    }
}
