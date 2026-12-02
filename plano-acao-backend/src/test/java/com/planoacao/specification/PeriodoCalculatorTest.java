package com.planoacao.specification;

import com.planoacao.domain.enums.TipoPeriodo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

class PeriodoCalculatorTest {

    @Test
    void deveCalcularIntervaloAnual() {
        var intervalo = PeriodoCalculator.calcular(2026, TipoPeriodo.ANUAL, null);
        assertThat(intervalo.inicio()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThat(intervalo.fimExclusivo()).isEqualTo(LocalDateTime.of(2027, 1, 1, 0, 0));
    }

    @Test
    void deveCalcularSemestres() {
        var s1 = PeriodoCalculator.calcular(2026, TipoPeriodo.SEMESTRE, 1);
        assertThat(s1.inicio()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThat(s1.fimExclusivo()).isEqualTo(LocalDateTime.of(2026, 7, 1, 0, 0));

        var s2 = PeriodoCalculator.calcular(2026, TipoPeriodo.SEMESTRE, 2);
        assertThat(s2.inicio()).isEqualTo(LocalDateTime.of(2026, 7, 1, 0, 0));
        assertThat(s2.fimExclusivo()).isEqualTo(LocalDateTime.of(2027, 1, 1, 0, 0));
    }

    @Test
    void deveCalcularTrimestresEBimestres() {
        var t3 = PeriodoCalculator.calcular(2026, TipoPeriodo.TRIMESTRE, 3);
        assertThat(t3.inicio()).isEqualTo(LocalDateTime.of(2026, 7, 1, 0, 0));
        assertThat(t3.fimExclusivo()).isEqualTo(LocalDateTime.of(2026, 10, 1, 0, 0));

        var b6 = PeriodoCalculator.calcular(2026, TipoPeriodo.BIMESTRE, 6);
        assertThat(b6.inicio()).isEqualTo(LocalDateTime.of(2026, 11, 1, 0, 0));
        assertThat(b6.fimExclusivo()).isEqualTo(LocalDateTime.of(2027, 1, 1, 0, 0));
    }

    @Test
    void deveRejeitarNumeroPeriodoForaDaFaixaOuNulo() {
        assertThatThrownBy(() -> PeriodoCalculator.calcular(2026, TipoPeriodo.TRIMESTRE, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PeriodoCalculator.calcular(2026, TipoPeriodo.SEMESTRE, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PeriodoCalculator.calcular(2026, TipoPeriodo.BIMESTRE, 7))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
