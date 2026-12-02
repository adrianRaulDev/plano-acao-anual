package com.planoacao.controller;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.StatusEvento;
import com.planoacao.domain.enums.TipoPeriodo;
import com.planoacao.dto.evento.EventoRequest;
import com.planoacao.dto.evento.EventoResponse;
import com.planoacao.dto.evento.HistoricoAlteracaoResponse;
import com.planoacao.service.EventoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/eventos")
@RequiredArgsConstructor
@Tag(name = "Eventos", description = "Cadastro, edição, filtros por período/calendário e histórico de alterações")
public class EventoController {

    private final EventoService eventoService;

    @GetMapping
    @Operation(summary = "Lista eventos filtrando por período (anual/semestre/trimestre/bimestre) ou janela do calendário")
    public ResponseEntity<List<EventoResponse>> listar(
            @RequestParam(required = false) UUID planoId,
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) TipoPeriodo tipoPeriodo,
            @RequestParam(required = false) Integer numeroPeriodo,
            @Parameter(description = "Início da janela do calendário (ISO-8601 com offset, ex.: 2026-03-01T00:00:00-03:00)",
                    example = "2026-03-01T00:00:00-03:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime inicio,
            @Parameter(description = "Fim da janela do calendário (ISO-8601 com offset, ex.: 2026-03-31T23:59:59-03:00)",
                    example = "2026-03-31T23:59:59-03:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fim,
            @RequestParam(required = false) StatusEvento status
    ) {
        ZoneId fusoServidor = ZoneId.systemDefault();
        LocalDateTime inicioLocal = inicio != null ? inicio.atZoneSameInstant(fusoServidor).toLocalDateTime() : null;
        LocalDateTime fimLocal = fim != null ? fim.atZoneSameInstant(fusoServidor).toLocalDateTime() : null;
        return ResponseEntity.ok(eventoService.listar(planoId, ano, tipoPeriodo, numeroPeriodo, inicioLocal, fimLocal, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca detalhes de um evento pelo ID")
    public ResponseEntity<EventoResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(eventoService.buscarPorId(id));
    }

    @PostMapping
    @Operation(summary = "Cadastra um novo evento e registra a criação no histórico")
    public ResponseEntity<EventoResponse> criar(@Valid @RequestBody EventoRequest request,
                                                @AuthenticationPrincipal Usuario autor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventoService.criar(request, autor));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um evento e registra automaticamente cada campo alterado no histórico")
    public ResponseEntity<EventoResponse> atualizar(@PathVariable UUID id,
                                                    @Valid @RequestBody EventoRequest request,
                                                    @AuthenticationPrincipal Usuario autor) {
        return ResponseEntity.ok(eventoService.atualizar(id, request, autor));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'GESTOR')")
    @Operation(summary = "Remove um evento do plano e seus anexos no storage (restrito a ADMIN e GESTOR)")
    public ResponseEntity<Void> deletar(@PathVariable UUID id,
                                        @AuthenticationPrincipal Usuario autor) {
        eventoService.deletar(id, autor);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/historico")
    @Operation(summary = "Lista o histórico cronológico de alterações de um evento (inclusive excluídos)")
    public ResponseEntity<List<HistoricoAlteracaoResponse>> listarHistorico(@PathVariable UUID id) {
        return ResponseEntity.ok(eventoService.listarHistorico(id));
    }
}
