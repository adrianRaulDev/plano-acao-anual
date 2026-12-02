package com.planoacao.dto.evento;

import com.planoacao.domain.enums.StatusEvento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public record EventoRequest(
        @NotNull(message = "O plano anual é obrigatório.")
        UUID planoId,

        @NotBlank(message = "O título do evento é obrigatório.")
        @Size(max = 180, message = "O título deve ter no máximo 180 caracteres.")
        String titulo,

        String descricao,

        @NotNull(message = "A data de início é obrigatória.")
        LocalDateTime dataInicio,

        @NotNull(message = "A data de término é obrigatória.")
        LocalDateTime dataFim,

        StatusEvento status,

        @NotNull(message = "O responsável pelo evento é obrigatório.")
        UUID responsavelId
) {}
