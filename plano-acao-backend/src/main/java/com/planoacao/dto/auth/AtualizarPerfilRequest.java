package com.planoacao.dto.auth;

import com.planoacao.domain.enums.PerfilUsuario;
import jakarta.validation.constraints.NotNull;

public record AtualizarPerfilRequest(
        @NotNull(message = "O perfil do usuário é obrigatório.")
        PerfilUsuario perfil
) {}
