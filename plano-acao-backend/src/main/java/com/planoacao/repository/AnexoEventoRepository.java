package com.planoacao.repository;

import com.planoacao.domain.entity.AnexoEvento;
import com.planoacao.domain.enums.EtapaAnexo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnexoEventoRepository extends JpaRepository<AnexoEvento, UUID> {

    @EntityGraph(attributePaths = {"enviadoPor"})
    List<AnexoEvento> findByEventoIdOrderByEnviadoEmDesc(UUID eventoId);

    @EntityGraph(attributePaths = {"evento", "evento.plano", "enviadoPor"})
    Optional<AnexoEvento> findWithDetailsById(UUID id);

    @Query("SELECT a.chaveStorage FROM AnexoEvento a WHERE a.evento.plano.id = :planoId")
    List<String> findChavesStorageByPlanoId(@Param("planoId") UUID planoId);

    boolean existsByEventoIdAndEtapa(UUID eventoId, EtapaAnexo etapa);
}
