package com.planoacao.dto.anexo;

import com.planoacao.domain.entity.AnexoEvento;
import com.planoacao.domain.enums.EtapaAnexo;

import java.time.LocalDateTime;
import java.util.UUID;

public record AnexoResponse(
        UUID id,
        UUID eventoId,
        EtapaAnexo etapa,
        String nomeOriginal,
        String contentType,
        Long tamanhoBytes,
        UUID enviadoPorId,
        String enviadoPorNome,
        LocalDateTime enviadoEm
) {
    public static AnexoResponse from(AnexoEvento anexo) {
        return new AnexoResponse(
                anexo.getId(),
                anexo.getEvento().getId(),
                anexo.getEtapa(),
                anexo.getNomeOriginal(),
                anexo.getContentType(),
                anexo.getTamanhoBytes(),
                anexo.getEnviadoPor().getId(),
                anexo.getEnviadoPor().getNome(),
                anexo.getEnviadoEm()
        );
    }
}
