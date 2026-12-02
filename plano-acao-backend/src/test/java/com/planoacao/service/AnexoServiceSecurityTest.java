package com.planoacao.service;

import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.entity.PlanoAnual;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.EtapaAnexo;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.domain.enums.StatusPlano;
import com.planoacao.repository.AnexoEventoRepository;
import com.planoacao.repository.EventoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnexoServiceSecurityTest {

    @Mock private AnexoEventoRepository anexoRepository;
    @Mock private EventoRepository eventoRepository;
    @Mock private StorageService storageService;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks private AnexoService anexoService;

    private Usuario dono;
    private Usuario outroMembro;
    private Evento evento;

    @BeforeEach
    void setup() {
        dono = Usuario.builder().id(UUID.randomUUID()).nome("Dono").email("dono@x.com").perfil(PerfilUsuario.MEMBRO).build();
        outroMembro = Usuario.builder().id(UUID.randomUUID()).nome("Outro").email("outro@x.com").perfil(PerfilUsuario.MEMBRO).build();
        evento = Evento.builder()
                .id(UUID.randomUUID())
                .plano(PlanoAnual.builder().id(UUID.randomUUID()).ano(2026).titulo("2026").status(StatusPlano.ATIVO).build())
                .titulo("Evento Teste")
                .responsavel(dono)
                .criadoPor(dono)
                .build();
    }

    @Test
    void deveBloquearExtensaoHtmlESvg() {
        when(eventoRepository.findWithDetailsById(evento.getId())).thenReturn(Optional.of(evento));

        var html = new MockMultipartFile("arquivo", "xss.html", "text/html", "<script>alert(1)</script>".getBytes());
        var svg = new MockMultipartFile("arquivo", "xss.svg", "image/svg+xml", "<svg onload=alert(1)>".getBytes());

        assertThatThrownBy(() -> anexoService.upload(evento.getId(), EtapaAnexo.PRE_EVENTO, html, dono))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Tipo de arquivo não permitido");

        assertThatThrownBy(() -> anexoService.upload(evento.getId(), EtapaAnexo.PRE_EVENTO, svg, dono))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveBloquearPathTraversalEAssinaturaFalsificada() {
        when(eventoRepository.findWithDetailsById(evento.getId())).thenReturn(Optional.of(evento));

        var traversal = new MockMultipartFile("arquivo", "../../evil.pdf", "application/pdf", "%PDF-1.7".getBytes());
        assertThatThrownBy(() -> anexoService.upload(evento.getId(), EtapaAnexo.PRE_EVENTO, traversal, dono))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Nome de arquivo inválido");

        var pdfFalso = new MockMultipartFile("arquivo", "relatorio.pdf", "application/pdf",
                "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> anexoService.upload(evento.getId(), EtapaAnexo.PRE_EVENTO, pdfFalso, dono))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("não corresponde à extensão");
    }

    @Test
    void deveBloquearUploadDeMembroSemPermissaoNoEvento() {
        when(eventoRepository.findWithDetailsById(evento.getId())).thenReturn(Optional.of(evento));
        var pdfValido = new MockMultipartFile("arquivo", "ata.pdf", "application/pdf", "%PDF-1.7\nconteudo".getBytes());

        assertThatThrownBy(() -> anexoService.upload(evento.getId(), EtapaAnexo.POS_EVENTO, pdfValido, outroMembro))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(storageService);
    }

    @Test
    void deveAceitarPdfValidoParaResponsavel() {
        when(eventoRepository.findWithDetailsById(evento.getId())).thenReturn(Optional.of(evento));
        when(anexoRepository.save(any())).thenAnswer(inv -> {
            var a = inv.getArgument(0, com.planoacao.domain.entity.AnexoEvento.class);
            a.setId(UUID.randomUUID());
            return a;
        });

        var pdfValido = new MockMultipartFile("arquivo", "relatorio_final.pdf", "application/octet-stream",
                "%PDF-1.7\nconteudo valido".getBytes(StandardCharsets.UTF_8));

        var res = anexoService.upload(evento.getId(), EtapaAnexo.POS_EVENTO, pdfValido, dono);
        assertThat(res.contentType()).isEqualTo("application/pdf");
        verify(storageService).upload(anyString(), any(byte[].class), eq("application/pdf"));
    }

    @Test
    void deveBloquearUploadEmPlanoEncerrado() {
        evento.getPlano().setStatus(StatusPlano.ENCERRADO);
        when(eventoRepository.findWithDetailsById(evento.getId())).thenReturn(Optional.of(evento));

        var pdfValido = new MockMultipartFile("arquivo", "relatorio.pdf", "application/pdf", "%PDF-1.7\nvalido".getBytes());
        assertThatThrownBy(() -> anexoService.upload(evento.getId(), EtapaAnexo.POS_EVENTO, pdfValido, dono))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("encerrado");
        verifyNoInteractions(storageService);
    }

    @Test
    void deveSanitizarHeaderContentDispositionContraCrlf() {
        StorageService realStorage = new StorageService(null, null);
        String header = realStorage.montarContentDispositionSeguro("relatorio\r\nSet-Cookie: evil=1\".pdf");
        assertThat(header).doesNotContain("\r").doesNotContain("\n");
        assertThat(header).startsWith("attachment; filename=\"");
    }
}
