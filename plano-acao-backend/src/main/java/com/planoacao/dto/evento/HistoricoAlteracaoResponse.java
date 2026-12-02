package com.planoacao.dto.evento;

import com.planoacao.domain.entity.HistoricoAlteracao;

import java.time.LocalDateTime;
import java.util.UUID;

public record HistoricoAlteracaoResponse(
        UUID id,
        String entidade,
        UUID entidadeId,
        String campo,
        String valorAnterior,
        String valorNovo,
        UUID usuarioId,
        String usuarioNome,
        LocalDateTime alteradoEm
) {
    public static HistoricoAlteracaoResponse from(HistoricoAlteracao item) {
        return new HistoricoAlteracaoResponse(
                item.getId(),
                item.getEntidade(),
                item.getEntidadeId(),
                item.getCampo(),
                item.getValorAnterior(),
                item.getValorNovo(),
                item.getUsuario().getId(),
                item.getUsuario().getNome(),
                item.getAlteradoEm()
        );
    }
}
