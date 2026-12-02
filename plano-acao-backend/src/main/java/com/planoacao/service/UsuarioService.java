package com.planoacao.service;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.dto.auth.AdminCreateUserRequest;
import com.planoacao.dto.auth.UsuarioResponse;
import com.planoacao.dto.auth.UsuarioResumoResponse;
import com.planoacao.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResumoResponse> listarAtivosResumo() {
        return usuarioRepository.findByAtivoTrueOrderByNomeAsc()
                .stream()
                .map(UsuarioResumoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodosCompleto() {
        return usuarioRepository.findAllByOrderByAtivoDescNomeAsc()
                .stream()
                .map(UsuarioResponse::from)
                .toList();
    }

    @Transactional
    public UsuarioResponse criarPorAdmin(AdminCreateUserRequest request) {
        String emailNormalizado = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new IllegalStateException("Já existe um usuário cadastrado com este e-mail.");
        }

        Usuario novo = Usuario.builder()
                .nome(request.nome().trim())
                .email(emailNormalizado)
                .senhaHash(passwordEncoder.encode(request.senha()))
                .perfil(request.perfil())
                .ativo(true)
                .build();

        return UsuarioResponse.from(usuarioRepository.save(novo));
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(UUID usuarioId, PerfilUsuario novoPerfil, Usuario adminAtual) {
        Usuario alvo = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));

        if (alvo.getId().equals(adminAtual.getId()) && novoPerfil != PerfilUsuario.ADMIN) {
            throw new IllegalArgumentException("Você não pode remover o próprio perfil de administrador.");
        }

        if (alvo.getPerfil() == PerfilUsuario.ADMIN
                && Boolean.TRUE.equals(alvo.getAtivo())
                && novoPerfil != PerfilUsuario.ADMIN
                && usuarioRepository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new IllegalStateException("Não é possível rebaixar o único administrador ativo do sistema.");
        }

        alvo.setPerfil(novoPerfil);
        return UsuarioResponse.from(usuarioRepository.save(alvo));
    }

    @Transactional
    public UsuarioResponse atualizarStatus(UUID usuarioId, boolean ativo, Usuario adminAtual) {
        Usuario alvo = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));

        if (alvo.getId().equals(adminAtual.getId()) && !ativo) {
            throw new IllegalArgumentException("Você não pode desativar a própria conta.");
        }

        if (!ativo
                && alvo.getPerfil() == PerfilUsuario.ADMIN
                && Boolean.TRUE.equals(alvo.getAtivo())
                && usuarioRepository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new IllegalStateException("Não é possível desativar o único administrador ativo do sistema.");
        }

        alvo.setAtivo(ativo);
        return UsuarioResponse.from(usuarioRepository.save(alvo));
    }

    @Transactional
    public void redefinirSenha(UUID usuarioId, String novaSenha) {
        Usuario alvo = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));

        alvo.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(alvo);
    }
}
