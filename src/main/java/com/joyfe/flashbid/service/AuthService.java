package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.AuthResponse;
import com.joyfe.flashbid.dto.LoginRequest;
import com.joyfe.flashbid.dto.UserRequest;
import com.joyfe.flashbid.dto.UserResponse;
import com.joyfe.flashbid.exception.InvalidOperationException;
import com.joyfe.flashbid.mapper.UserMapper;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.repository.UserRepository;
import com.joyfe.flashbid.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserService userService;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            UserService userService,
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse login(LoginRequest request) {
        if (request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new InvalidOperationException("Debes introducir email y contraseña");
        }

        User user = userRepository.findByEmail(request.email().trim())
                .orElseThrow(() -> new InvalidOperationException("Email o contraseña incorrectos"));

        if (!user.isActive()) {
            throw new InvalidOperationException("Esta cuenta está desactivada");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidOperationException("Email o contraseña incorrectos");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, userMapper.toResponse(user));
    }

    public AuthResponse register(UserRequest request) {
        if (request.password() == null || request.password().length() < 4) {
            throw new InvalidOperationException("La contraseña debe tener al menos 4 caracteres");
        }

        UserResponse created = userService.create(request);
        User user = userService.getExistingUser(created.id());
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, created);
    }
}
