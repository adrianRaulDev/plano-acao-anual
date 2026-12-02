package com.planoacao.controller;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.dto.plano.AtualizarStatusPlanoRequest;
import com.planoacao.dto.plano.ExpurgarPlanoRequest;
import com.planoacao.dto.plano.PlanoAnualRequest;
import com.planoacao.dto.plano.PlanoAnualResponse;
import com.planoacao.service.PlanoAnualService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/planos")
@RequiredArgsConstructor
@Tag(name = "Planos Anuais", description = "Gestão do ciclo de vida dos planos anuais")
public class PlanoAnualController {

    private final PlanoAnualService planoAnualService;

    @GetMapping
    @Operation(summary = "Lista todos os planos anuais cadastrados com contagem de eventos")
    public ResponseEntity<List<PlanoAnualResponse>> listar() {
        return ResponseEntity.ok(planoAnualService.listar());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTOR')")
    @Operation(summary = "Cria um novo plano anual (restrito a ADMIN e GESTOR)")
    public ResponseEntity<PlanoAnualResponse> criar(@Valid @RequestBody PlanoAnualRequest request,
                                                    @AuthenticationPrincipal Usuario autor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(planoAnualService.criar(request, autor));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTOR')")
    @Operation(summary = "Altera o status do plano anual (ex.: encerrar ciclo em modo somente leitura ou reabrir)")
    public ResponseEntity<PlanoAnualResponse> atualizarStatus(@PathVariable UUID id,
                                                              @Valid @RequestBody AtualizarStatusPlanoRequest request,
                                                              @AuthenticationPrincipal Usuario autor) {
        return ResponseEntity.ok(planoAnualService.atualizarStatus(id, request.status(), autor));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTOR')")
    @Operation(summary = "Exclui um plano anual apenas se não houver eventos vinculados (restrito a ADMIN e GESTOR)")
    public ResponseEntity<Void> deletarSeVazio(@PathVariable UUID id,
                                               @AuthenticationPrincipal Usuario autor) {
        planoAnualService.deletarSeVazio(id, autor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/expurgar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Expurga permanentemente um plano ENCERRADO, seus eventos, notificações e anexos no S3/MinIO (restrito a ADMIN)")
    public ResponseEntity<Void> expurgar(@PathVariable UUID id,
                                         @Valid @RequestBody ExpurgarPlanoRequest request,
                                         @AuthenticationPrincipal Usuario autor) {
        planoAnualService.expurgar(id, request.anoConfirmacao(), autor);
        return ResponseEntity.noContent().build();
    }
}
