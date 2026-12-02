package com.ilgarscode.edurank.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-that-is-long-enough-0123456789";

    @Test
    void missingOrShortSecretFailsFast() {
        assertThatThrownBy(() -> new JwtService("", 60))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> new JwtService("too-short", 60))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tokenRoundTrip() {
        JwtService jwtService = new JwtService(SECRET, 60);

        String token = jwtService.generateToken("AAA0001", "STUDENT");

        assertThat(jwtService.extractStudentId(token)).isEqualTo("AAA0001");
        assertThat(jwtService.extractRole(token)).isEqualTo("STUDENT");
        assertThat(jwtService.getExpirationSeconds()).isEqualTo(3600);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtService attacker = new JwtService(
                "another-secret-that-is-also-long-enough-987654", 60);
        JwtService server = new JwtService(SECRET, 60);

        String forged = attacker.generateToken("ADM0001", "ADMIN");

        assertThatThrownBy(() -> server.extractStudentId(forged))
                .isInstanceOf(JwtException.class);
    }
}
