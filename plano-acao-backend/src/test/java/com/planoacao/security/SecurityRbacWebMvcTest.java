package com.planoacao.security;

import com.planoacao.controller.*;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.dto.auth.UsuarioResponse;
import com.planoacao.dto.plano.PlanoAnualResponse;
import com.planoacao.domain.enums.StatusPlano;
import com.planoacao.exception.GlobalExceptionHandler;
import com.planoacao.repository.UsuarioRepository;
import com.planoacao.scheduler.NotificacaoScheduler;
import com.planoacao.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        AuthController.class,
        PlanoAnualController.class,
        EventoController.class,
        NotificacaoController.class,
        UsuarioController.class
})
@Import({SecurityConfig.class, JwtAuthFilter.class, RateLimitFilter.class, GlobalExceptionHandler.class})
class SecurityRbacWebMvcTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RateLimitFilter rateLimitFilter;

    @MockitoBean private JwtService jwtService;
    @MockitoBean private UsuarioRepository usuarioRepository;
    @MockitoBean private AuthService authService;
    @MockitoBean private PlanoAnualService planoAnualService;
    @MockitoBean private EventoService eventoService;
    @MockitoBean private NotificacaoService notificacaoService;
    @MockitoBean private NotificacaoScheduler notificacaoScheduler;
    @MockitoBean private UsuarioService usuarioService;

    @BeforeEach
    void limparRateLimit() {
        rateLimitFilter.limparBuckets();
    }

    @Test
    void requisicaoSemAutenticacaoDeveRetornar401Json() throws Exception {
        mockMvc.perform(get("/api/v1/planos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "MEMBRO")
    void membroNaoPodeCriarPlanoNemExcluirEventoNemDispararPendenciasNemCriarUsuario() throws Exception {
        mockMvc.perform(post("/api/v1/planos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ano\":2026,\"titulo\":\"Plano 2026\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/eventos/" + UUID.randomUUID()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/notificacoes/verificar-pendencias"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Novo\",\"email\":\"n@x.com\",\"senha\":\"Senha123\",\"perfil\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "GESTOR")
    void gestorPodeCriarPlanoMasNaoPodeCriarAdminOuDispararScheduler() throws Exception {
        when(planoAnualService.criar(any(), any())).thenReturn(
                new PlanoAnualResponse(UUID.randomUUID(), 2026, "Plano 2026", null, StatusPlano.ATIVO, 0L, LocalDateTime.now())
        );
        when(planoAnualService.atualizarStatus(any(), any(), any())).thenReturn(
                new PlanoAnualResponse(UUID.randomUUID(), 2026, "Plano 2026", null, StatusPlano.ENCERRADO, 0L, LocalDateTime.now())
        );

        mockMvc.perform(post("/api/v1/planos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ano\":2026,\"titulo\":\"Plano 2026\"}"))
                .andExpect(status().isCreated());

        UUID planoId = UUID.randomUUID();
        mockMvc.perform(patch("/api/v1/planos/" + planoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ENCERRADO\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/planos/" + planoId))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/planos/" + planoId + "/expurgar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"anoConfirmacao\":2026}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/notificacoes/verificar-pendencias"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Novo\",\"email\":\"n@x.com\",\"senha\":\"Senha123\",\"perfil\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());

        UUID alvoId = UUID.randomUUID();
        mockMvc.perform(patch("/api/v1/usuarios/" + alvoId + "/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"perfil\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/usuarios/" + alvoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativo\":false}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/usuarios/" + alvoId + "/senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"novaSenha\":\"NovaSenha123\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminPodeCriarUsuarioEDispararVerificacaoPendencias() throws Exception {
        when(usuarioService.criarPorAdmin(any())).thenReturn(
                new UsuarioResponse(UUID.randomUUID(), "Gestor X", "gx@x.com", PerfilUsuario.GESTOR, true, LocalDateTime.now())
        );
        when(notificacaoScheduler.gerarNotificacoesPendentes()).thenReturn(2);

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Gestor X\",\"email\":\"gx@x.com\",\"senha\":\"Senha123\",\"perfil\":\"GESTOR\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/notificacoes/verificar-pendencias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.geradas").value(2));

        mockMvc.perform(post("/api/v1/planos/" + UUID.randomUUID() + "/expurgar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"anoConfirmacao\":2026}"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void jsonMalformadoDeveRetornar400EmVezDe500() throws Exception {
        mockMvc.perform(post("/api/v1/planos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ano\": \"invalido\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed JSON"));
    }

    @Test
    void cadastroComSenhaFracaDeveRetornar400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Raul\",\"email\":\"raul@x.com\",\"senha\":\"12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.senha").exists());
    }

    @Test
    void deveAplicarRateLimitEmAuthLogin() throws Exception {
        for (int i = 0; i < 15; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"a@x.com\",\"senha\":\"Senha123\"}"));
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@x.com\",\"senha\":\"Senha123\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}
