package com.planoacao.controller;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.dto.auth.AdminCreateUserRequest;
import com.planoacao.dto.auth.AtualizarPerfilRequest;
import com.planoacao.dto.auth.AtualizarStatusUsuarioRequest;
import com.planoacao.dto.auth.RedefinirSenhaRequest;
import com.planoacao.dto.auth.UsuarioResponse;
import com.planoacao.dto.auth.UsuarioResumoResponse;
import com.planoacao.service.UsuarioService;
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
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuários", description = "Listagem enxuta da equipe e gestão administrativa de usuários")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    @Operation(summary = "Lista resumo (id, nome, perfil) dos usuários ativos sem expor e-mails")
    public ResponseEntity<List<UsuarioResumoResponse>> listarAtivos() {
        return ResponseEntity.ok(usuarioService.listarAtivosResumo());
    }

    @GetMapping("/gerenciar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lista detalhes completos de todos os usuários (ativos e inativos) — restrito a ADMIN")
    public ResponseEntity<List<UsuarioResponse>> listarCompleto() {
        return ResponseEntity.ok(usuarioService.listarTodosCompleto());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cadastra um usuário com perfil específico (restrito a ADMIN)")
    public ResponseEntity<UsuarioResponse> criarPorAdmin(@Valid @RequestBody AdminCreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criarPorAdmin(request));
    }

    @PatchMapping("/{id}/perfil")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Altera o perfil de acesso de um usuário (restrito a ADMIN)")
    public ResponseEntity<UsuarioResponse> atualizarPerfil(@PathVariable UUID id,
                                                           @Valid @RequestBody AtualizarPerfilRequest request,
                                                           @AuthenticationPrincipal Usuario adminAtual) {
        return ResponseEntity.ok(usuarioService.atualizarPerfil(id, request.perfil(), adminAtual));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativa ou desativa a conta de um usuário (restrito a ADMIN)")
    public ResponseEntity<UsuarioResponse> atualizarStatus(@PathVariable UUID id,
                                                           @Valid @RequestBody AtualizarStatusUsuarioRequest request,
                                                           @AuthenticationPrincipal Usuario adminAtual) {
        return ResponseEntity.ok(usuarioService.atualizarStatus(id, request.ativo(), adminAtual));
    }

    @PatchMapping("/{id}/senha")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Redefine a senha de um usuário (restrito a ADMIN)")
    public ResponseEntity<Void> redefinirSenha(@PathVariable UUID id,
                                               @Valid @RequestBody RedefinirSenhaRequest request) {
        usuarioService.redefinirSenha(id, request.novaSenha());
        return ResponseEntity.noContent().build();
    }
}
