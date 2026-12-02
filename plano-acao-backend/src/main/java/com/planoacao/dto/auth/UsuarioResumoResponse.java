package com.planoacao.dto.auth;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;

import java.util.UUID;

public record UsuarioResumoResponse(
        UUID id,
        String nome,
        PerfilUsuario perfil
) {
    public static UsuarioResumoResponse from(Usuario usuario) {
        return new UsuarioResumoResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getPerfil()
        );
    }
}
