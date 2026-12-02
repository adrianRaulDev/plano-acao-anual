package com.planoacao.dto.plano;

import com.planoacao.domain.entity.PlanoAnual;
import com.planoacao.domain.enums.StatusPlano;

import java.time.LocalDateTime;
import java.util.UUID;

public record PlanoAnualResponse(
        UUID id,
        Integer ano,
        String titulo,
        String descricao,
        StatusPlano status,
        long totalEventos,
        LocalDateTime criadoEm
) {
    public static PlanoAnualResponse from(PlanoAnual plano) {
        return from(plano, 0L);
    }

    public static PlanoAnualResponse from(PlanoAnual plano, long totalEventos) {
        return new PlanoAnualResponse(
                plano.getId(),
                plano.getAno(),
                plano.getTitulo(),
                plano.getDescricao(),
                plano.getStatus(),
                totalEventos,
                plano.getCriadoEm()
        );
    }
}
