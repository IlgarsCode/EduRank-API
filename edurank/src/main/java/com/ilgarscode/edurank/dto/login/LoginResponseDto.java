package com.ilgarscode.edurank.dto.login;

public record LoginResponseDto(
        String token,
        String tokenType,
        long expiresInSeconds,
        String role
) {
}
