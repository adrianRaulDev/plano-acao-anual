package com.planoacao.dto.anexo;

import java.util.UUID;

public record DownloadUrlResponse(
        UUID anexoId,
        String nomeOriginal,
        String url,
        long expiraEmSegundos
) {}
