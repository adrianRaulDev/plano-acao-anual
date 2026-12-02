package com.planoacao.dto.notificacao;

import com.planoacao.domain.entity.Notificacao;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificacaoResponse(
        UUID id,
        UUID eventoId,
        String eventoTitulo,
        String tipo,
        String mensagem,
        Boolean lida,
        LocalDateTime criadaEm
) {
    public static NotificacaoResponse from(Notificacao notificacao) {
        return new NotificacaoResponse(
                notificacao.getId(),
                notificacao.getEvento() != null ? notificacao.getEvento().getId() : null,
                notificacao.getEvento() != null ? notificacao.getEvento().getTitulo() : null,
                notificacao.getTipo(),
                notificacao.getMensagem(),
                notificacao.getLida(),
                notificacao.getCriadaEm()
        );
    }
}
