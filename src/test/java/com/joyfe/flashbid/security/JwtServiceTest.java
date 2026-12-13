package com.joyfe.flashbid.security;

import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.model.UserRole;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "Zmxhc2hiaWQtc3VwZXItc2VjcmV0LWtleS1wYXJhLWRlc2Fycm9sbG8tMjAyNg==";

    @Test
    void generateAndValidateTokenReturnsExpectedSubject() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600_000L);
        User user = new User("andres_dev", "andres@flashbid.es", "hash",
                UserRole.USER, null, null, true, LocalDateTime.now());
        user.setId(2L);

        String token = jwtService.generateToken(user);

        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3);
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("andres@flashbid.es");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600_000L);

        assertThat(jwtService.isTokenValid("invalid.jwt.token")).isFalse();
    }
}
