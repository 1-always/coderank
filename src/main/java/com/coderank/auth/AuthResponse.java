package com.coderank.auth;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMinutes
) {
}
