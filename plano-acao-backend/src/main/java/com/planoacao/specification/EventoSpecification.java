package com.planoacao.specification;

import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.enums.StatusEvento;
import com.planoacao.domain.enums.TipoPeriodo;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.UUID;

public final class EventoSpecification {

    private EventoSpecification() {}

    public static Specification<Evento> porPlano(UUID planoId) {
        return (root, query, cb) -> planoId == null ? null : cb.equal(root.get("plano").get("id"), planoId);
    }

    public static Specification<Evento> porStatus(StatusEvento status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    public static Specification<Evento> porPeriodo(Integer ano, TipoPeriodo tipo, Integer numero) {
        if (ano == null) return null;
        var intervalo = PeriodoCalculator.calcular(ano, tipo, numero);
        return (root, query, cb) -> cb.and(
                cb.greaterThanOrEqualTo(root.get("dataInicio"), intervalo.inicio()),
                cb.lessThan(root.get("dataInicio"), intervalo.fimExclusivo())
        );
    }

    public static Specification<Evento> porIntervaloCalendario(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null) return null;
        return (root, query, cb) -> cb.and(
                cb.lessThanOrEqualTo(root.get("dataInicio"), fim),
                cb.greaterThanOrEqualTo(root.get("dataFim"), inicio)
        );
    }
}
