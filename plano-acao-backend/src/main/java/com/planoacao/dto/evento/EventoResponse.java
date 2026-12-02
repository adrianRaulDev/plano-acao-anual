package com.planoacao.dto.evento;

import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.enums.StatusEvento;
import com.planoacao.domain.enums.StatusPlano;

import java.time.LocalDateTime;
import java.util.UUID;

public record EventoResponse(
        UUID id,
        UUID planoId,
        Integer planoAno,
        StatusPlano planoStatus,
        String titulo,
        String descricao,
        LocalDateTime dataInicio,
        LocalDateTime dataFim,
        StatusEvento status,
        UUID responsavelId,
        String responsavelNome,
        UUID criadoPorId,
        String criadoPorNome,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static EventoResponse from(Evento evento) {
        return new EventoResponse(
                evento.getId(),
                evento.getPlano().getId(),
                evento.getPlano().getAno(),
                evento.getPlano().getStatus(),
                evento.getTitulo(),
                evento.getDescricao(),
                evento.getDataInicio(),
                evento.getDataFim(),
                evento.getStatus(),
                evento.getResponsavel().getId(),
                evento.getResponsavel().getNome(),
                evento.getCriadoPor().getId(),
                evento.getCriadoPor().getNome(),
                evento.getCriadoEm(),
                evento.getAtualizadoEm()
        );
    }
}
