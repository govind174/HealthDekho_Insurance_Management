package com.healthdekho.dto.auth;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        CustomerProfileDto customer
) {
}
