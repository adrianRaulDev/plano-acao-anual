package com.planoacao.repository;

import com.planoacao.domain.entity.HistoricoAlteracao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HistoricoAlteracaoRepository extends JpaRepository<HistoricoAlteracao, UUID> {

    @EntityGraph(attributePaths = {"usuario"})
    List<HistoricoAlteracao> findByEntidadeAndEntidadeIdOrderByAlteradoEmDesc(String entidade, UUID entidadeId);
}
