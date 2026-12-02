package com.planoacao.service;

import com.planoacao.domain.entity.AnexoEvento;
import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.entity.PlanoAnual;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.domain.enums.StatusEvento;
import com.planoacao.domain.enums.StatusPlano;
import com.planoacao.domain.enums.TipoPeriodo;
import com.planoacao.dto.evento.EventoRequest;
import com.planoacao.dto.evento.EventoResponse;
import com.planoacao.dto.evento.HistoricoAlteracaoResponse;
import com.planoacao.repository.AnexoEventoRepository;
import com.planoacao.repository.EventoRepository;
import com.planoacao.repository.HistoricoAlteracaoRepository;
import com.planoacao.repository.PlanoAnualRepository;
import com.planoacao.repository.UsuarioRepository;
import com.planoacao.specification.EventoSpecification;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;
    private final PlanoAnualRepository planoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AnexoEventoRepository anexoRepository;
    private final HistoricoAlteracaoRepository historicoRepository;
    private final AuditoriaService auditoriaService;
    private final StorageService storageService;

    @Transactional(readOnly = true)
    public List<EventoResponse> listar(UUID planoId, Integer ano, TipoPeriodo tipo, Integer numero,
                                       LocalDateTime inicioCal, LocalDateTime fimCal, StatusEvento status) {
        Specification<Evento> spec = Specification.where(EventoSpecification.porPlano(planoId))
                .and(EventoSpecification.porStatus(status))
                .and(inicioCal != null && fimCal != null
                        ? EventoSpecification.porIntervaloCalendario(inicioCal, fimCal)
                        : EventoSpecification.porPeriodo(ano, tipo, numero));

        return eventoRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "dataInicio"))
                .stream()
                .map(EventoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventoResponse buscarPorId(UUID id) {
        Evento evento = eventoRepository.findWithDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evento não encontrado."));
        return EventoResponse.from(evento);
    }

    @Transactional
    public EventoResponse criar(EventoRequest req, Usuario autor) {
        validarDatas(req.dataInicio(), req.dataFim());

        if (autor.getPerfil() == PerfilUsuario.MEMBRO && !autor.getId().equals(req.responsavelId())) {
            throw new AccessDeniedException("Membros só podem atribuir novos eventos a si mesmos.");
        }

        var plano = planoRepository.findById(req.planoId())
                .orElseThrow(() -> new EntityNotFoundException("Plano anual não encontrado."));
        validarPlanoEditavel(plano, "Não é possível cadastrar eventos em um plano anual encerrado.");

        var responsavel = usuarioRepository.findByIdAndAtivoTrue(req.responsavelId())
                .orElseThrow(() -> new EntityNotFoundException("Responsável ativo não encontrado."));

        Evento evento = Evento.builder()
                .plano(plano)
                .titulo(req.titulo().trim())
                .descricao(req.descricao())
                .dataInicio(req.dataInicio())
                .dataFim(req.dataFim())
                .status(req.status() != null ? req.status() : StatusEvento.PLANEJADO)
                .responsavel(responsavel)
                .criadoPor(autor)
                .build();

        Evento salvo = eventoRepository.save(evento);
        auditoriaService.registrarCriacaoEvento(salvo, autor);
        return EventoResponse.from(salvo);
    }

    @Transactional
    public EventoResponse atualizar(UUID id, EventoRequest req, Usuario autor) {
        validarDatas(req.dataInicio(), req.dataFim());

        Evento evento = eventoRepository.findWithDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evento não encontrado."));

        validarPlanoEditavel(evento.getPlano(), "Este evento pertence a um plano anual encerrado (somente leitura).");
        validarPermissaoEdicao(evento, autor, req.responsavelId());

        var snapshotAntes = AuditoriaService.EventoSnapshot.from(evento);

        if (!evento.getPlano().getId().equals(req.planoId())) {
            var novoPlano = planoRepository.findById(req.planoId())
                    .orElseThrow(() -> new EntityNotFoundException("Plano anual não encontrado."));
            validarPlanoEditavel(novoPlano, "Não é possível mover o evento para um plano anual encerrado.");
            evento.setPlano(novoPlano);
        }

        if (!evento.getResponsavel().getId().equals(req.responsavelId())) {
            var novoResponsavel = usuarioRepository.findByIdAndAtivoTrue(req.responsavelId())
                    .orElseThrow(() -> new EntityNotFoundException("Responsável ativo não encontrado."));
            evento.setResponsavel(novoResponsavel);
        }

        evento.setTitulo(req.titulo().trim());
        evento.setDescricao(req.descricao());
        evento.setDataInicio(req.dataInicio());
        evento.setDataFim(req.dataFim());
        if (req.status() != null) {
            evento.setStatus(req.status());
        }

        Evento atualizado = eventoRepository.save(evento);
        var snapshotDepois = AuditoriaService.EventoSnapshot.from(atualizado);

        auditoriaService.registrarAlteracoesEvento(atualizado.getId(), snapshotAntes, snapshotDepois, autor);
        return EventoResponse.from(atualizado);
    }

    @Transactional
    public void deletar(UUID id, Usuario autor) {
        Evento evento = eventoRepository.findWithDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evento não encontrado."));

        if (autor.getPerfil() == PerfilUsuario.MEMBRO) {
            throw new AccessDeniedException("Apenas gestores e administradores podem excluir eventos.");
        }

        validarPlanoEditavel(evento.getPlano(), "Não é possível excluir eventos de um plano anual encerrado.");

        List<String> chavesAnexos = anexoRepository.findByEventoIdOrderByEnviadoEmDesc(evento.getId())
                .stream()
                .map(AnexoEvento::getChaveStorage)
                .toList();

        auditoriaService.registrarAcaoEvento(evento.getId(), "EXCLUSAO", evento.getTitulo(), null, autor);
        eventoRepository.delete(evento);
        eventoRepository.flush();

        executarAposCommit(() -> chavesAnexos.forEach(storageService::removerSilenciosamente));
    }

    @Transactional(readOnly = true)
    public List<HistoricoAlteracaoResponse> listarHistorico(UUID eventoId) {
        List<HistoricoAlteracaoResponse> historico = historicoRepository
                .findByEntidadeAndEntidadeIdOrderByAlteradoEmDesc(AuditoriaService.ENTIDADE_EVENTO, eventoId)
                .stream()
                .map(HistoricoAlteracaoResponse::from)
                .toList();

        if (historico.isEmpty() && !eventoRepository.existsById(eventoId)) {
            throw new EntityNotFoundException("Evento não encontrado.");
        }
        return historico;
    }

    private void validarPlanoEditavel(PlanoAnual plano, String mensagem) {
        if (plano.getStatus() == StatusPlano.ENCERRADO) {
            throw new IllegalStateException(mensagem);
        }
    }

    private void validarPermissaoEdicao(Evento evento, Usuario autor, UUID novoResponsavelId) {
        boolean gestorOuAdmin = autor.getPerfil() == PerfilUsuario.ADMIN || autor.getPerfil() == PerfilUsuario.GESTOR;
        if (gestorOuAdmin) {
            return;
        }
        boolean ehResponsavelOuCriador = evento.getResponsavel().getId().equals(autor.getId())
                || evento.getCriadoPor().getId().equals(autor.getId());
        if (!ehResponsavelOuCriador) {
            throw new AccessDeniedException("Você só pode editar eventos sob sua responsabilidade.");
        }
        if (!evento.getResponsavel().getId().equals(novoResponsavelId)) {
            throw new AccessDeniedException("Apenas gestores e administradores podem transferir o responsável do evento.");
        }
    }

    private void validarDatas(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null || fim.isBefore(inicio)) {
            throw new IllegalArgumentException("A data de término deve ser igual ou posterior à data de início.");
        }
    }

    private void executarAposCommit(Runnable acao) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    acao.run();
                }
            });
        } else {
            acao.run();
        }
    }
}
