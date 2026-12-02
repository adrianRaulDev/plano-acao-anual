package com.planoacao.service;

import com.planoacao.domain.enums.TipoPeriodo;
import com.planoacao.dto.dashboard.DashboardResumoResponse;
import com.planoacao.repository.EventoRepository;
import com.planoacao.specification.PeriodoCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final EventoRepository eventoRepository;

    @Transactional(readOnly = true)
    public DashboardResumoResponse obterResumo(Integer ano, TipoPeriodo tipoPeriodo, Integer numeroPeriodo) {
        int anoAlvo = ano != null ? ano : LocalDate.now().getYear();
        TipoPeriodo tipoAlvo = tipoPeriodo != null ? tipoPeriodo : TipoPeriodo.ANUAL;
        var intervalo = PeriodoCalculator.calcular(anoAlvo, tipoAlvo, numeroPeriodo);

        var resumo = eventoRepository.calcularResumoDashboard(
                intervalo.inicio(),
                intervalo.fimExclusivo(),
                LocalDateTime.now()
        );

        return new DashboardResumoResponse(
                anoAlvo,
                tipoAlvo,
                tipoAlvo == TipoPeriodo.ANUAL ? null : numeroPeriodo,
                resumo.getTotalCadastrados(),
                resumo.getJaOcorreram(),
                resumo.getVaoAcontecer(),
                resumo.getPendentesPosRelatorio()
        );
    }
}
