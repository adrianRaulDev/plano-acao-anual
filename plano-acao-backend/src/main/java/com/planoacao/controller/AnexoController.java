package com.planoacao.controller;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.EtapaAnexo;
import com.planoacao.dto.anexo.AnexoResponse;
import com.planoacao.dto.anexo.DownloadUrlResponse;
import com.planoacao.service.AnexoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Anexos", description = "Upload, listagem e download pré-assinado de relatórios pré e pós-evento")
public class AnexoController {

    private final AnexoService anexoService;

    @GetMapping("/eventos/{eventoId}/anexos")
    @Operation(summary = "Lista todos os anexos (pré e pós-evento) de um evento")
    public ResponseEntity<List<AnexoResponse>> listarPorEvento(@PathVariable UUID eventoId) {
        return ResponseEntity.ok(anexoService.listarPorEvento(eventoId));
    }

    @PostMapping(value = "/eventos/{eventoId}/anexos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Envia um relatório pré ou pós-evento para o storage S3/MinIO")
    public ResponseEntity<AnexoResponse> upload(@PathVariable UUID eventoId,
                                                @RequestParam("etapa") EtapaAnexo etapa,
                                                @RequestParam("arquivo") MultipartFile arquivo,
                                                @AuthenticationPrincipal Usuario autor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(anexoService.upload(eventoId, etapa, arquivo, autor));
    }

    @GetMapping("/anexos/{anexoId}/download")
    @Operation(summary = "Gera uma URL temporária pré-assinada para download seguro do anexo")
    public ResponseEntity<DownloadUrlResponse> gerarLinkDownload(@PathVariable UUID anexoId) {
        return ResponseEntity.ok(anexoService.gerarLinkDownload(anexoId));
    }

    @DeleteMapping("/anexos/{anexoId}")
    @Operation(summary = "Remove o anexo do storage e do banco de dados")
    public ResponseEntity<Void> remover(@PathVariable UUID anexoId,
                                        @AuthenticationPrincipal Usuario autor) {
        anexoService.remover(anexoId, autor);
        return ResponseEntity.noContent().build();
    }
}
