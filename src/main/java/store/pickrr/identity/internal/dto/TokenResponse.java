package store.pickrr.identity.internal.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
