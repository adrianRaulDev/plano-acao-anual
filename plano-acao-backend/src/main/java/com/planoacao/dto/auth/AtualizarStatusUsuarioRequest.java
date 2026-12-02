package com.planoacao.dto.auth;

import jakarta.validation.constraints.NotNull;

public record AtualizarStatusUsuarioRequest(
        @NotNull(message = "O status ativo é obrigatório.")
        Boolean ativo
) {}
