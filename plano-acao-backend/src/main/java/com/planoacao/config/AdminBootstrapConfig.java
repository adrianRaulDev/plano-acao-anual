package com.planoacao.config;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.bootstrap.admin.enabled", havingValue = "true")
public class AdminBootstrapConfig implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin.nome:Administrador Local}")
    private String adminNome;

    @Value("${app.bootstrap.admin.email}")
    private String adminEmail;

    @Value("${app.bootstrap.admin.password}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (usuarioRepository.existsByPerfil(PerfilUsuario.ADMIN)) {
            return;
        }
        String emailNormalizado = adminEmail.trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            return;
        }

        usuarioRepository.save(Usuario.builder()
                .nome(adminNome.trim())
                .email(emailNormalizado)
                .senhaHash(passwordEncoder.encode(adminPassword))
                .perfil(PerfilUsuario.ADMIN)
                .ativo(true)
                .build());

        log.warn("[DEV BOOTSTRAP] Usuário ADMIN inicial criado: {} (desabilitado automaticamente em produção).",
                emailNormalizado);
    }
}
