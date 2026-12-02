package com.planoacao.service;

import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.entity.HistoricoAlteracao;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.repository.HistoricoAlteracaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    public static final String ENTIDADE_EVENTO = "EVENTO";
    public static final String ENTIDADE_PLANO = "PLANO_ANUAL";

    private final HistoricoAlteracaoRepository historicoRepository;

    public record EventoSnapshot(
            String plano,
            String titulo,
            String descricao,
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            String status,
            String responsavelNome
    ) {
        public static EventoSnapshot from(Evento e) {
            return new EventoSnapshot(
                    e.getPlano().getAno() + " - " + e.getPlano().getTitulo(),
                    e.getTitulo(),
                    e.getDescricao(),
                    e.getDataInicio(),
                    e.getDataFim(),
                    e.getStatus().name(),
                    e.getResponsavel().getNome()
            );
        }
    }

    public void registrarCriacaoEvento(Evento evento, Usuario autor) {
        registrarAcaoEvento(evento.getId(), "CRIACAO", null, "Evento criado: " + evento.getTitulo(), autor);
    }

    public void registrarAcaoEvento(UUID eventoId, String campo, String valorAnterior, String valorNovo, Usuario autor) {
        historicoRepository.save(HistoricoAlteracao.builder()
                .entidade(ENTIDADE_EVENTO)
                .entidadeId(eventoId)
                .campo(campo)
                .valorAnterior(valorAnterior)
                .valorNovo(valorNovo)
                .usuario(autor)
                .build());
    }

    public void registrarAcaoPlano(UUID planoId, String campo, String valorAnterior, String valorNovo, Usuario autor) {
        historicoRepository.save(HistoricoAlteracao.builder()
                .entidade(ENTIDADE_PLANO)
                .entidadeId(planoId)
                .campo(campo)
                .valorAnterior(valorAnterior)
                .valorNovo(valorNovo)
                .usuario(autor)
                .build());
    }

    public void registrarAlteracoesEvento(UUID eventoId, EventoSnapshot antes, EventoSnapshot depois, Usuario autor) {
        List<HistoricoAlteracao> logs = new ArrayList<>();

        comparar(logs, eventoId, "plano", antes.plano(), depois.plano(), autor);
        comparar(logs, eventoId, "titulo", antes.titulo(), depois.titulo(), autor);
        comparar(logs, eventoId, "descricao", antes.descricao(), depois.descricao(), autor);
        comparar(logs, eventoId, "dataInicio", String.valueOf(antes.dataInicio()), String.valueOf(depois.dataInicio()), autor);
        comparar(logs, eventoId, "dataFim", String.valueOf(antes.dataFim()), String.valueOf(depois.dataFim()), autor);
        comparar(logs, eventoId, "status", antes.status(), depois.status(), autor);
        comparar(logs, eventoId, "responsavel", antes.responsavelNome(), depois.responsavelNome(), autor);

        if (!logs.isEmpty()) {
            historicoRepository.saveAll(logs);
        }
    }

    private void comparar(List<HistoricoAlteracao> logs, UUID entidadeId, String campo,
                          String valorAntes, String valorDepois, Usuario autor) {
        if (!Objects.equals(valorAntes, valorDepois)) {
            logs.add(HistoricoAlteracao.builder()
                    .entidade(ENTIDADE_EVENTO)
                    .entidadeId(entidadeId)
                    .campo(campo)
                    .valorAnterior(valorAntes)
                    .valorNovo(valorDepois)
                    .usuario(autor)
                    .build());
        }
    }
}
