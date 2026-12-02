package com.planoacao.service;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private UsuarioService usuarioService;

    private Usuario admin1;
    private Usuario admin2;
    private Usuario membro;

    @BeforeEach
    void setup() {
        admin1 = Usuario.builder().id(UUID.randomUUID()).nome("Admin 1").email("a1@x.com").perfil(PerfilUsuario.ADMIN).ativo(true).build();
        admin2 = Usuario.builder().id(UUID.randomUUID()).nome("Admin 2").email("a2@x.com").perfil(PerfilUsuario.ADMIN).ativo(true).build();
        membro = Usuario.builder().id(UUID.randomUUID()).nome("Membro").email("m@x.com").perfil(PerfilUsuario.MEMBRO).ativo(true).build();
    }

    @Test
    void adminNaoPodeRemoverProprioPerfilAdminNemSeDesativar() {
        when(usuarioRepository.findById(admin1.getId())).thenReturn(Optional.of(admin1));

        assertThatThrownBy(() -> usuarioService.atualizarPerfil(admin1.getId(), PerfilUsuario.GESTOR, admin1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("próprio perfil");

        assertThatThrownBy(() -> usuarioService.atualizarStatus(admin1.getId(), false, admin1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("própria conta");
    }

    @Test
    void naoPodeDesativarOuRebaixarUnicoAdminAtivo() {
        when(usuarioRepository.findById(admin2.getId())).thenReturn(Optional.of(admin2));
        when(usuarioRepository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> usuarioService.atualizarPerfil(admin2.getId(), PerfilUsuario.MEMBRO, admin1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("único administrador");

        assertThatThrownBy(() -> usuarioService.atualizarStatus(admin2.getId(), false, admin1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("único administrador");
    }

    @Test
    void adminPodePromoverMembroEDesativarERedefinirSenha() {
        when(usuarioRepository.findById(membro.getId())).thenReturn(Optional.of(membro));
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(passwordEncoder.encode("NovaSenha123")).thenReturn("$2a$hash");

        var promovido = usuarioService.atualizarPerfil(membro.getId(), PerfilUsuario.GESTOR, admin1);
        assertThat(promovido.perfil()).isEqualTo(PerfilUsuario.GESTOR);

        var desativado = usuarioService.atualizarStatus(membro.getId(), false, admin1);
        assertThat(desativado.ativo()).isFalse();

        usuarioService.redefinirSenha(membro.getId(), "NovaSenha123");
        assertThat(membro.getSenhaHash()).isEqualTo("$2a$hash");
    }
}
