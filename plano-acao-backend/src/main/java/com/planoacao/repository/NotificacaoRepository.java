package com.planoacao.repository;

import com.planoacao.domain.entity.Notificacao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificacaoRepository extends JpaRepository<Notificacao, UUID> {

    @EntityGraph(attributePaths = {"evento"})
    List<Notificacao> findByUsuarioIdAndLidaFalseOrderByCriadaEmDesc(UUID usuarioId);

    @EntityGraph(attributePaths = {"evento"})
    List<Notificacao> findByUsuarioIdOrderByCriadaEmDesc(UUID usuarioId);

    @EntityGraph(attributePaths = {"evento"})
    Optional<Notificacao> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    boolean existsByUsuarioIdAndEventoIdAndTipo(UUID usuarioId, UUID eventoId, String tipo);

    @Modifying
    @Query("UPDATE Notificacao n SET n.lida = true WHERE n.usuario.id = :usuarioId AND n.lida = false")
    int marcarTodasComoLidas(@Param("usuarioId") UUID usuarioId);

    @Modifying
    @Query("DELETE FROM Notificacao n WHERE n.evento.id IN (SELECT e.id FROM Evento e WHERE e.plano.id = :planoId)")
    int deletarPorPlanoId(@Param("planoId") UUID planoId);
}
