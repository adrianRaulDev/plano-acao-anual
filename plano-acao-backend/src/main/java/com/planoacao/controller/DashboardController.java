package com.planoacao.controller;

import com.planoacao.domain.enums.TipoPeriodo;
import com.planoacao.dto.dashboard.DashboardResumoResponse;
import com.planoacao.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Indicadores consolidados filtrados por período")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/resumo")
    @Operation(summary = "Retorna métricas agregadas de eventos por ano, semestre, trimestre ou bimestre")
    public ResponseEntity<DashboardResumoResponse> obterResumo(
            @RequestParam(required = false) Integer ano,
            @RequestParam(defaultValue = "ANUAL") TipoPeriodo tipoPeriodo,
            @RequestParam(required = false) Integer numeroPeriodo
    ) {
        return ResponseEntity.ok(dashboardService.obterResumo(ano, tipoPeriodo, numeroPeriodo));
    }
}
