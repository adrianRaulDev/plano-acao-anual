package com.planoacao.scheduler;

import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.entity.Notificacao;
import com.planoacao.repository.EventoRepository;
import com.planoacao.repository.NotificacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificacaoScheduler {

    public static final String TIPO_PRE_EVENTO = "PENDENCIA_PRE_RELATORIO";
    public static final String TIPO_POS_EVENTO = "PENDENCIA_POS_RELATORIO";

    private static final DateTimeFormatter DATA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final EventoRepository eventoRepository;
    private final NotificacaoRepository notificacaoRepository;

    @Value("${app.notificacoes.dias-antecedencia-pre-evento:3}")
    private int diasAntecedenciaPreEvento;

    @Scheduled(cron = "${app.notificacoes.cron:0 0 7 * * *}")
    public void executarRotinaDiaria() {
        int totalGeradas = gerarNotificacoesPendentes();
        log.info("Rotina automática de notificações finalizada. {} nova(s) notificação(ões) criada(s).", totalGeradas);
    }

    public int gerarNotificacoesPendentes() {
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime limitePreEvento = agora.plusDays(diasAntecedenciaPreEvento);
        int geradas = 0;

        List<Evento> proximosSemPre = eventoRepository.buscarProximosSemPreRelatorio(agora, limitePreEvento);
        for (Evento evento : proximosSemPre) {
            String mensagem = String.format(
                    "O evento \"%s\" está agendado para %s e ainda não possui relatório pré-evento anexado.",
                    evento.getTitulo(),
                    evento.getDataInicio().format(DATA_FMT)
            );
            if (salvarSeNaoExistir(evento, TIPO_PRE_EVENTO, mensagem)) {
                geradas++;
            }
        }

        List<Evento> encerradosSemPos = eventoRepository.buscarEncerradosSemPosRelatorio(agora);
        for (Evento evento : encerradosSemPos) {
            String mensagem = String.format(
                    "O evento \"%s\" foi encerrado em %s e aguarda o envio do relatório pós-evento.",
                    evento.getTitulo(),
                    evento.getDataFim().format(DATA_FMT)
            );
            if (salvarSeNaoExistir(evento, TIPO_POS_EVENTO, mensagem)) {
                geradas++;
            }
        }

        return geradas;
    }

    private boolean salvarSeNaoExistir(Evento evento, String tipo, String mensagem) {
        if (notificacaoRepository.existsByUsuarioIdAndEventoIdAndTipo(
                evento.getResponsavel().getId(), evento.getId(), tipo)) {
            return false;
        }
        try {
            notificacaoRepository.saveAndFlush(Notificacao.builder()
                    .usuario(evento.getResponsavel())
                    .evento(evento)
                    .tipo(tipo)
                    .mensagem(mensagem)
                    .lida(false)
                    .build());
            return true;
        } catch (DataIntegrityViolationException e) {
            // Outro worker já inseriu simultaneamente (protegido pelo índice UNIQUE da migration V2)
            log.debug("Notificação duplicada ignorada por concorrência: evento={}, tipo={}", evento.getId(), tipo);
            return false;
        }
    }
}
