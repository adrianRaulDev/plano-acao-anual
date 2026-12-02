package com.planoacao.service;

import com.planoacao.domain.entity.PlanoAnual;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.StatusPlano;
import com.planoacao.dto.plano.PlanoAnualRequest;
import com.planoacao.dto.plano.PlanoAnualResponse;
import com.planoacao.repository.AnexoEventoRepository;
import com.planoacao.repository.EventoRepository;
import com.planoacao.repository.NotificacaoRepository;
import com.planoacao.repository.PlanoAnualRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlanoAnualService {

    private final PlanoAnualRepository planoRepository;
    private final EventoRepository eventoRepository;
    private final AnexoEventoRepository anexoRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final AuditoriaService auditoriaService;
    private final StorageService storageService;

    @Transactional(readOnly = true)
    public List<PlanoAnualResponse> listar() {
        Map<UUID, Long> contagemPorPlano = eventoRepository.contarEventosPorPlano()
                .stream()
                .collect(Collectors.toMap(
                        EventoRepository.PlanoEventoCountProjection::getPlanoId,
                        EventoRepository.PlanoEventoCountProjection::getTotal
                ));

        return planoRepository.findAll(Sort.by(Sort.Direction.DESC, "ano"))
                .stream()
                .map(p -> PlanoAnualResponse.from(p, contagemPorPlano.getOrDefault(p.getId(), 0L)))
                .toList();
    }

    @Transactional
    public PlanoAnualResponse criar(PlanoAnualRequest request, Usuario autor) {
        if (planoRepository.existsByAno(request.ano())) {
            throw new IllegalStateException("Já existe um plano anual cadastrado para o ano " + request.ano() + ".");
        }

        PlanoAnual plano = PlanoAnual.builder()
                .ano(request.ano())
                .titulo(request.titulo().trim())
                .descricao(request.descricao())
                .status(request.status() != null ? request.status() : StatusPlano.ATIVO)
                .build();

        PlanoAnual salvo = planoRepository.save(plano);
        if (autor != null) {
            auditoriaService.registrarAcaoPlano(
                    salvo.getId(),
                    "CRIACAO",
                    null,
                    salvo.getAno() + " - " + salvo.getTitulo() + " (" + salvo.getStatus().name() + ")",
                    autor
            );
        }
        return PlanoAnualResponse.from(salvo, 0L);
    }

    @Transactional
    public PlanoAnualResponse atualizarStatus(UUID id, StatusPlano novoStatus, Usuario autor) {
        PlanoAnual plano = planoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Plano anual não encontrado."));

        long totalEventos = eventoRepository.countByPlanoId(id);
        StatusPlano statusAnterior = plano.getStatus();
        if (statusAnterior == novoStatus) {
            return PlanoAnualResponse.from(plano, totalEventos);
        }

        plano.setStatus(novoStatus);
        PlanoAnual salvo = planoRepository.save(plano);

        if (autor != null) {
            auditoriaService.registrarAcaoPlano(
                    salvo.getId(),
                    "status",
                    statusAnterior.name(),
                    novoStatus.name(),
                    autor
            );
        }
        return PlanoAnualResponse.from(salvo, totalEventos);
    }

    @Transactional
    public void deletarSeVazio(UUID id, Usuario autor) {
        PlanoAnual plano = planoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Plano anual não encontrado."));

        long totalEventos = eventoRepository.countByPlanoId(id);
        if (totalEventos > 0) {
            throw new IllegalStateException(
                    "Este ciclo possui " + totalEventos + " evento(s) vinculado(s) e não pode ser excluído diretamente. "
                            + "Encerre o ciclo para arquivá-lo em modo somente leitura ou use o expurgo administrativo."
            );
        }

        if (autor != null) {
            auditoriaService.registrarAcaoPlano(
                    plano.getId(),
                    "EXCLUSAO",
                    plano.getAno() + " - " + plano.getTitulo(),
                    null,
                    autor
            );
        }
        planoRepository.delete(plano);
    }

    @Transactional
    public void expurgar(UUID id, Integer anoConfirmacao, Usuario autor) {
        PlanoAnual plano = planoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Plano anual não encontrado."));

        if (plano.getStatus() != StatusPlano.ENCERRADO) {
            throw new IllegalStateException(
                    "Apenas ciclos com status ENCERRADO podem ser expurgados. Encerre o ciclo primeiro."
            );
        }

        if (!plano.getAno().equals(anoConfirmacao)) {
            throw new IllegalArgumentException(
                    "O ano de confirmação informado não corresponde ao ano do ciclo (" + plano.getAno() + ")."
            );
        }

        long totalEventos = eventoRepository.countByPlanoId(id);
        List<String> chavesAnexos = anexoRepository.findChavesStorageByPlanoId(id);

        // Remove notificações ligadas aos eventos deste plano para evitar alertas órfãos
        notificacaoRepository.deletarPorPlanoId(id);

        if (autor != null) {
            auditoriaService.registrarAcaoPlano(
                    plano.getId(),
                    "EXPURGO",
                    plano.getAno() + " - " + plano.getTitulo(),
                    String.format("Expurgo concluído (%d evento(s) e %d anexo(s) removidos)",
                            totalEventos, chavesAnexos.size()),
                    autor
            );
        }

        planoRepository.delete(plano);
        planoRepository.flush();

        // Apaga arquivos físicos do MinIO/S3 apenas após o commit confirmado no banco
        executarAposCommit(() -> chavesAnexos.forEach(storageService::removerSilenciosamente));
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
