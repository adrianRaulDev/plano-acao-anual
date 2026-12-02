package com.planoacao.controller;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.dto.notificacao.NotificacaoResponse;
import com.planoacao.scheduler.NotificacaoScheduler;
import com.planoacao.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notificacoes")
@RequiredArgsConstructor
@Tag(name = "Notificações", description = "Alertas do usuário autenticado sobre prazos e relatórios pendentes")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;
    private final NotificacaoScheduler notificacaoScheduler;

    @GetMapping
    @Operation(summary = "Lista as notificações do usuário logado")
    public ResponseEntity<List<NotificacaoResponse>> listar(
            @AuthenticationPrincipal Usuario usuario,
            @RequestParam(defaultValue = "false") boolean apenasNaoLidas
    ) {
        return ResponseEntity.ok(notificacaoService.listar(usuario, apenasNaoLidas));
    }

    @PatchMapping("/{id}/lida")
    @Operation(summary = "Marca uma notificação específica como lida")
    public ResponseEntity<NotificacaoResponse> marcarComoLida(@PathVariable UUID id,
                                                              @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(notificacaoService.marcarComoLida(id, usuario));
    }

    @PatchMapping("/ler-todas")
    @Operation(summary = "Marca todas as notificações não lidas do usuário como lidas")
    public ResponseEntity<Map<String, Integer>> marcarTodasComoLidas(@AuthenticationPrincipal Usuario usuario) {
        int atualizadas = notificacaoService.marcarTodasComoLidas(usuario);
        return ResponseEntity.ok(Map.of("atualizadas", atualizadas));
    }

    @PostMapping("/verificar-pendencias")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Executa sob demanda a verificação de pendências (restrito a ADMIN)")
    public ResponseEntity<Map<String, Integer>> verificarPendencias() {
        int geradas = notificacaoScheduler.gerarNotificacoesPendentes();
        return ResponseEntity.ok(Map.of("geradas", geradas));
    }
}
