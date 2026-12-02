package com.planoacao.dto.plano;

import com.planoacao.domain.enums.StatusPlano;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PlanoAnualRequest(
        @NotNull(message = "O ano é obrigatório.")
        @Min(value = 2000, message = "O ano deve ser maior ou igual a 2000.")
        @Max(value = 2100, message = "O ano deve ser menor ou igual a 2100.")
        Integer ano,

        @NotBlank(message = "O título do plano é obrigatório.")
        @Size(max = 150, message = "O título deve ter no máximo 150 caracteres.")
        String titulo,

        String descricao,

        StatusPlano status
) {}
