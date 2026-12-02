package com.planoacao.service;

import com.planoacao.domain.entity.PlanoAnual;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.domain.enums.StatusPlano;
import com.planoacao.repository.AnexoEventoRepository;
import com.planoacao.repository.EventoRepository;
import com.planoacao.repository.NotificacaoRepository;
import com.planoacao.repository.PlanoAnualRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanoAnualServiceTest {

    @Mock private PlanoAnualRepository planoRepository;
    @Mock private EventoRepository eventoRepository;
    @Mock private AnexoEventoRepository anexoRepository;
    @Mock private NotificacaoRepository notificacaoRepository;
    @Mock private AuditoriaService auditoriaService;
    @Mock private StorageService storageService;

    @InjectMocks private PlanoAnualService planoAnualService;

    private Usuario admin;
    private PlanoAnual planoAtivo;
    private PlanoAnual planoEncerrado;

    @BeforeEach
    void setup() {
        admin = Usuario.builder().id(UUID.randomUUID()).nome("Admin").email("admin@x.com").perfil(PerfilUsuario.ADMIN).build();
        planoAtivo = PlanoAnual.builder().id(UUID.randomUUID()).ano(2026).titulo("Plano 2026").status(StatusPlano.ATIVO).build();
        planoEncerrado = PlanoAnual.builder().id(UUID.randomUUID()).ano(2025).titulo("Plano 2025").status(StatusPlano.ENCERRADO).build();
    }

    @Test
    void deveEncerrarPlanoEAuditarTransicaoDeStatus() {
        when(planoRepository.findById(planoAtivo.getId())).thenReturn(Optional.of(planoAtivo));
        when(eventoRepository.countByPlanoId(planoAtivo.getId())).thenReturn(3L);
        when(planoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var res = planoAnualService.atualizarStatus(planoAtivo.getId(), StatusPlano.ENCERRADO, admin);
        assertThat(res.status()).isEqualTo(StatusPlano.ENCERRADO);
        assertThat(res.totalEventos()).isEqualTo(3L);
        verify(auditoriaService).registrarAcaoPlano(planoAtivo.getId(), "status", "ATIVO", "ENCERRADO", admin);
    }

    @Test
    void deveExcluirPlanoQuandoEstiverVazio() {
        when(planoRepository.findById(planoAtivo.getId())).thenReturn(Optional.of(planoAtivo));
        when(eventoRepository.countByPlanoId(planoAtivo.getId())).thenReturn(0L);

        planoAnualService.deletarSeVazio(planoAtivo.getId(), admin);

        verify(auditoriaService).registrarAcaoPlano(eq(planoAtivo.getId()), eq("EXCLUSAO"), anyString(), isNull(), eq(admin));
        verify(planoRepository).delete(planoAtivo);
    }

    @Test
    void deveBloquearExclusaoNormalQuandoPlanoPossuiEventos() {
        when(planoRepository.findById(planoAtivo.getId())).thenReturn(Optional.of(planoAtivo));
        when(eventoRepository.countByPlanoId(planoAtivo.getId())).thenReturn(4L);

        assertThatThrownBy(() -> planoAnualService.deletarSeVazio(planoAtivo.getId(), admin))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("4 evento(s)");
        verify(planoRepository, never()).delete(any());
    }

    @Test
    void deveBloquearExpurgoSePlanoNaoEstiverEncerradoOuAnoNaoBater() {
        when(planoRepository.findById(planoAtivo.getId())).thenReturn(Optional.of(planoAtivo));
        assertThatThrownBy(() -> planoAnualService.expurgar(planoAtivo.getId(), 2026, admin))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ENCERRADO");

        when(planoRepository.findById(planoEncerrado.getId())).thenReturn(Optional.of(planoEncerrado));
        assertThatThrownBy(() -> planoAnualService.expurgar(planoEncerrado.getId(), 2026, admin))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ano de confirmação");
    }

    @Test
    void deveExpurgarPlanoEncerradoLimpandoNotificacoesEStorage() {
        when(planoRepository.findById(planoEncerrado.getId())).thenReturn(Optional.of(planoEncerrado));
        when(eventoRepository.countByPlanoId(planoEncerrado.getId())).thenReturn(2L);
        when(anexoRepository.findChavesStorageByPlanoId(planoEncerrado.getId()))
                .thenReturn(List.of("eventos/1/pre/a.pdf", "eventos/1/pos/b.pdf"));

        planoAnualService.expurgar(planoEncerrado.getId(), 2025, admin);

        verify(notificacaoRepository).deletarPorPlanoId(planoEncerrado.getId());
        verify(auditoriaService).registrarAcaoPlano(eq(planoEncerrado.getId()), eq("EXPURGO"), anyString(), contains("2 evento(s) e 2 anexo(s)"), eq(admin));
        verify(planoRepository).delete(planoEncerrado);
        verify(planoRepository).flush();
        verify(storageService).removerSilenciosamente("eventos/1/pre/a.pdf");
        verify(storageService).removerSilenciosamente("eventos/1/pos/b.pdf");
    }
}
