package com.ilgarscode.edurank.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey signingKey;
    private final long expirationMillis;

    public JwtService(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-minutes:60}") long expirationMinutes
    ) {
        if (secret == null
                || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {

            throw new IllegalStateException(
                    "JWT secret is missing or too short. Set the JWT_SECRET environment "
                            + "variable (app.jwt.secret) to at least "
                            + MIN_SECRET_BYTES + " characters."
            );
        }

        this.signingKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );
        this.expirationMillis = expirationMinutes * 60 * 1000;
    }

    public String generateToken(
            String studentId,
            String role
    ) {

        Date now = new Date();

        return Jwts.builder()
                .setSubject(studentId)
                .claim("role", role)
                .setIssuedAt(now)
                .setExpiration(
                        new Date(now.getTime() + expirationMillis)
                )
                .signWith(signingKey)
                .compact();
    }

    public Claims extractClaims(String token) {

        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String extractStudentId(
            String token
    ) {

        return extractClaims(token)
                .getSubject();
    }

    public String extractRole(
            String token
    ) {

        return extractClaims(token)
                .get("role", String.class);
    }

    public long getExpirationSeconds() {
        return expirationMillis / 1000;
    }
}
