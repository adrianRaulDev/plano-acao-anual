package com.planoacao.dto.plano;

import com.planoacao.domain.enums.StatusPlano;
import jakarta.validation.constraints.NotNull;

public record AtualizarStatusPlanoRequest(
        @NotNull(message = "O status do plano é obrigatório.")
        StatusPlano status
) {}
