package com.planoacao.repository;

import com.planoacao.domain.entity.Evento;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventoRepository extends JpaRepository<Evento, UUID>, JpaSpecificationExecutor<Evento> {

    @Override
    @EntityGraph(attributePaths = {"plano", "responsavel", "criadoPor"})
    List<Evento> findAll(Specification<Evento> spec, Sort sort);

    @EntityGraph(attributePaths = {"plano", "responsavel", "criadoPor"})
    Optional<Evento> findWithDetailsById(UUID id);

    long countByPlanoId(UUID planoId);

    @Query("""
        SELECT e.plano.id AS planoId, COUNT(e.id) AS total
        FROM Evento e
        GROUP BY e.plano.id
    """)
    List<PlanoEventoCountProjection> contarEventosPorPlano();

    @Query("""
        SELECT
            COUNT(e.id) AS totalCadastrados,
            COUNT(CASE WHEN e.dataFim < :agora
                       AND e.status <> com.planoacao.domain.enums.StatusEvento.CANCELADO THEN 1 END) AS jaOcorreram,
            COUNT(CASE WHEN e.dataInicio >= :agora
                       AND e.status <> com.planoacao.domain.enums.StatusEvento.CANCELADO THEN 1 END) AS vaoAcontecer,
            COUNT(CASE WHEN e.dataFim < :agora
                       AND e.status <> com.planoacao.domain.enums.StatusEvento.CANCELADO
                       AND NOT EXISTS (
                           SELECT 1 FROM AnexoEvento a
                           WHERE a.evento.id = e.id
                             AND a.etapa = com.planoacao.domain.enums.EtapaAnexo.POS_EVENTO
                       ) THEN 1 END) AS pendentesPosRelatorio
        FROM Evento e
        WHERE e.dataInicio >= :inicio AND e.dataInicio < :fimExclusivo
    """)
    DashboardResumoProjection calcularResumoDashboard(
            @Param("inicio") LocalDateTime inicio,
            @Param("fimExclusivo") LocalDateTime fimExclusivo,
            @Param("agora") LocalDateTime agora
    );

    @Query("""
        SELECT e FROM Evento e
        JOIN FETCH e.responsavel
        WHERE e.status <> com.planoacao.domain.enums.StatusEvento.CANCELADO
          AND e.dataInicio >= :agora
          AND e.dataInicio <= :limite
          AND NOT EXISTS (
              SELECT 1 FROM AnexoEvento a
              WHERE a.evento.id = e.id
                AND a.etapa = com.planoacao.domain.enums.EtapaAnexo.PRE_EVENTO
          )
    """)
    List<Evento> buscarProximosSemPreRelatorio(
            @Param("agora") LocalDateTime agora,
            @Param("limite") LocalDateTime limite
    );

    @Query("""
        SELECT e FROM Evento e
        JOIN FETCH e.responsavel
        WHERE e.status <> com.planoacao.domain.enums.StatusEvento.CANCELADO
          AND e.dataFim < :agora
          AND NOT EXISTS (
              SELECT 1 FROM AnexoEvento a
              WHERE a.evento.id = e.id
                AND a.etapa = com.planoacao.domain.enums.EtapaAnexo.POS_EVENTO
          )
    """)
    List<Evento> buscarEncerradosSemPosRelatorio(@Param("agora") LocalDateTime agora);

    interface PlanoEventoCountProjection {
        UUID getPlanoId();
        long getTotal();
    }

    interface DashboardResumoProjection {
        long getTotalCadastrados();
        long getJaOcorreram();
        long getVaoAcontecer();
        long getPendentesPosRelatorio();
    }
}
