package com.planoacao.service;

import com.planoacao.domain.entity.Notificacao;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.dto.notificacao.NotificacaoResponse;
import com.planoacao.repository.NotificacaoRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;

    @Transactional(readOnly = true)
    public List<NotificacaoResponse> listar(Usuario usuario, boolean apenasNaoLidas) {
        List<Notificacao> lista = apenasNaoLidas
                ? notificacaoRepository.findByUsuarioIdAndLidaFalseOrderByCriadaEmDesc(usuario.getId())
                : notificacaoRepository.findByUsuarioIdOrderByCriadaEmDesc(usuario.getId());

        return lista.stream()
                .map(NotificacaoResponse::from)
                .toList();
    }

    @Transactional
    public NotificacaoResponse marcarComoLida(UUID notificacaoId, Usuario usuario) {
        Notificacao notificacao = notificacaoRepository.findByIdAndUsuarioId(notificacaoId, usuario.getId())
                .orElseThrow(() -> new EntityNotFoundException("Notificação não encontrada."));

        notificacao.setLida(true);
        return NotificacaoResponse.from(notificacaoRepository.save(notificacao));
    }

    @Transactional
    public int marcarTodasComoLidas(Usuario usuario) {
        return notificacaoRepository.marcarTodasComoLidas(usuario.getId());
    }
}
