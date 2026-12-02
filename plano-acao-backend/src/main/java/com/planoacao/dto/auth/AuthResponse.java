package com.planoacao.dto.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        UsuarioResponse usuario
) {
    public static AuthResponse bearer(String token, UsuarioResponse usuario) {
        return new AuthResponse(token, "Bearer", usuario);
    }
}
