package com.planoacao.service;

import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.entity.HistoricoAlteracao;
import com.planoacao.domain.entity.PlanoAnual;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.domain.enums.StatusEvento;
import com.planoacao.domain.enums.StatusPlano;
import com.planoacao.dto.evento.EventoRequest;
import com.planoacao.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoServiceSecurityTest {

    @Mock private EventoRepository eventoRepository;
    @Mock private PlanoAnualRepository planoRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private AnexoEventoRepository anexoRepository;
    @Mock private HistoricoAlteracaoRepository historicoRepository;
    @Mock private AuditoriaService auditoriaService;
    @Mock private StorageService storageService;

    @InjectMocks private EventoService eventoService;

    private Usuario membroA;
    private Usuario membroB;
    private Usuario gestor;
    private PlanoAnual plano2026;
    private PlanoAnual plano2027;
    private Evento eventoDeA;

    @BeforeEach
    void setup() {
        membroA = Usuario.builder().id(UUID.randomUUID()).nome("Membro A").email("a@x.com").perfil(PerfilUsuario.MEMBRO).ativo(true).build();
        membroB = Usuario.builder().id(UUID.randomUUID()).nome("Membro B").email("b@x.com").perfil(PerfilUsuario.MEMBRO).ativo(true).build();
        gestor = Usuario.builder().id(UUID.randomUUID()).nome("Gestor").email("g@x.com").perfil(PerfilUsuario.GESTOR).ativo(true).build();
        plano2026 = PlanoAnual.builder().id(UUID.randomUUID()).ano(2026).titulo("Plano 2026").status(StatusPlano.ATIVO).build();
        plano2027 = PlanoAnual.builder().id(UUID.randomUUID()).ano(2027).titulo("Plano 2027").status(StatusPlano.ATIVO).build();

        eventoDeA = Evento.builder()
                .id(UUID.randomUUID())
                .plano(plano2026)
                .titulo("Ação Original")
                .dataInicio(LocalDateTime.of(2026, 5, 10, 9, 0))
                .dataFim(LocalDateTime.of(2026, 5, 10, 10, 0))
                .status(StatusEvento.PLANEJADO)
                .responsavel(membroA)
                .criadoPor(membroA)
                .build();
    }

    @Test
    void membroNaoPodeCriarEventoAtribuidoAOutroUsuario() {
        var req = new EventoRequest(plano2026.getId(), "Novo", null,
                LocalDateTime.of(2026, 6, 1, 9, 0),
                LocalDateTime.of(2026, 6, 1, 10, 0),
                StatusEvento.PLANEJADO, membroB.getId());

        assertThatThrownBy(() -> eventoService.criar(req, membroA))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void membroNaoPodeEditarEventoDeOutroColega() {
        when(eventoRepository.findWithDetailsById(eventoDeA.getId())).thenReturn(Optional.of(eventoDeA));

        var req = new EventoRequest(plano2026.getId(), "Alterado", null,
                eventoDeA.getDataInicio(), eventoDeA.getDataFim(), StatusEvento.CONCLUIDO, membroA.getId());

        assertThatThrownBy(() -> eventoService.atualizar(eventoDeA.getId(), req, membroB))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void gestorPodeAlterarPlanoDoEventoEAuditar() {
        when(eventoRepository.findWithDetailsById(eventoDeA.getId())).thenReturn(Optional.of(eventoDeA));
        when(planoRepository.findById(plano2027.getId())).thenReturn(Optional.of(plano2027));
        when(eventoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var req = new EventoRequest(plano2027.getId(), "Ação Atualizada", "Desc",
                eventoDeA.getDataInicio(), eventoDeA.getDataFim(), StatusEvento.EM_ANDAMENTO, membroA.getId());

        var res = eventoService.atualizar(eventoDeA.getId(), req, gestor);
        assertThat(res.planoAno()).isEqualTo(2027);
        verify(auditoriaService).registrarAlteracoesEvento(eq(eventoDeA.getId()), any(), any(), eq(gestor));
    }

    @Test
    void deveBloquearCriacaoEdicaoEExclusaoEmPlanoEncerrado() {
        plano2026.setStatus(StatusPlano.ENCERRADO);
        when(planoRepository.findById(plano2026.getId())).thenReturn(Optional.of(plano2026));
        when(eventoRepository.findWithDetailsById(eventoDeA.getId())).thenReturn(Optional.of(eventoDeA));

        var req = new EventoRequest(plano2026.getId(), "Novo", null,
                eventoDeA.getDataInicio(), eventoDeA.getDataFim(), StatusEvento.PLANEJADO, gestor.getId());

        assertThatThrownBy(() -> eventoService.criar(req, gestor))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("encerrado");

        assertThatThrownBy(() -> eventoService.atualizar(eventoDeA.getId(), req, gestor))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("encerrado");

        assertThatThrownBy(() -> eventoService.deletar(eventoDeA.getId(), gestor))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("encerrado");
    }

    @Test
    void historicoContinuaAcessivelMesmoAposExclusaoDoEvento() {
        UUID eventoExcluidoId = UUID.randomUUID();
        var logExclusao = HistoricoAlteracao.builder()
                .id(UUID.randomUUID())
                .entidade(AuditoriaService.ENTIDADE_EVENTO)
                .entidadeId(eventoExcluidoId)
                .campo("EXCLUSAO")
                .valorAnterior("Evento Antigo")
                .usuario(gestor)
                .build();

        when(historicoRepository.findByEntidadeAndEntidadeIdOrderByAlteradoEmDesc(
                AuditoriaService.ENTIDADE_EVENTO, eventoExcluidoId))
                .thenReturn(List.of(logExclusao));

        var lista = eventoService.listarHistorico(eventoExcluidoId);
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).campo()).isEqualTo("EXCLUSAO");
    }
}
