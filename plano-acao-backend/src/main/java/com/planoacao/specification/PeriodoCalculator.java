package com.planoacao.specification;

import com.planoacao.domain.enums.TipoPeriodo;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class PeriodoCalculator {

    public record Intervalo(LocalDateTime inicio, LocalDateTime fimExclusivo) {}

    private PeriodoCalculator() {}

    public static Intervalo calcular(int ano, TipoPeriodo tipo, Integer numero) {
        if (tipo == null || tipo == TipoPeriodo.ANUAL) {
            return new Intervalo(
                    LocalDate.of(ano, 1, 1).atStartOfDay(),
                    LocalDate.of(ano + 1, 1, 1).atStartOfDay()
            );
        }

        if (numero == null) {
            throw new IllegalArgumentException("O número do período é obrigatório para " + tipo);
        }

        int mesesPorBloco = switch (tipo) {
            case SEMESTRE -> validarFaixa(numero, 1, 2, 6);
            case TRIMESTRE -> validarFaixa(numero, 1, 4, 3);
            case BIMESTRE -> validarFaixa(numero, 1, 6, 2);
            default -> 12;
        };

        int mesInicio = (numero - 1) * mesesPorBloco + 1;
        LocalDate dataInicio = LocalDate.of(ano, mesInicio, 1);
        LocalDate dataFimExclusiva = dataInicio.plusMonths(mesesPorBloco);

        return new Intervalo(dataInicio.atStartOfDay(), dataFimExclusiva.atStartOfDay());
    }

    private static int validarFaixa(int numero, int min, int max, int meses) {
        if (numero < min || numero > max) {
            throw new IllegalArgumentException("Número do período deve estar entre " + min + " e " + max);
        }
        return meses;
    }
}
