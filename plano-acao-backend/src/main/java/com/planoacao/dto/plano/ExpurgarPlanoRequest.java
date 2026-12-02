package com.planoacao.dto.plano;

import jakarta.validation.constraints.NotNull;

public record ExpurgarPlanoRequest(
        @NotNull(message = "O ano de confirmação é obrigatório para expurgar o plano.")
        Integer anoConfirmacao
) {}
