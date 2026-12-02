package com.planoacao.dto.dashboard;

import com.planoacao.domain.enums.TipoPeriodo;

public record DashboardResumoResponse(
        Integer ano,
        TipoPeriodo tipoPeriodo,
        Integer numeroPeriodo,
        long totalCadastrados,
        long jaOcorreram,
        long vaoAcontecer,
        long pendentesPosRelatorio
) {}
