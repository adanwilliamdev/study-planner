package com.studyplanner.dto;

public record AuthResponse(String token, String refreshToken, String tipo, String nome, String email) {
    public static AuthResponse bearer(String token, String refreshToken, String nome, String email) {
        return new AuthResponse(token, refreshToken, "Bearer", nome, email);
    }
}
