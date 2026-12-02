package com.planoacao.service;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.dto.auth.AuthResponse;
import com.planoacao.dto.auth.LoginRequest;
import com.planoacao.dto.auth.RegisterRequest;
import com.planoacao.dto.auth.UsuarioResponse;
import com.planoacao.repository.UsuarioRepository;
import com.planoacao.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthResponse login(LoginRequest request) {
        var authToken = new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.senha());
        var authentication = authenticationManager.authenticate(authToken);
        Usuario usuario = (Usuario) authentication.getPrincipal();

        String jwt = jwtService.gerarToken(usuario);
        return AuthResponse.bearer(jwt, UsuarioResponse.from(usuario));
    }

    @Transactional
    public AuthResponse registrar(RegisterRequest request) {
        String emailNormalizado = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new IllegalStateException("Não foi possível concluir o cadastro com os dados informados.");
        }

        // Auto-cadastro público sempre inicia como MEMBRO para impedir escalação de privilégio
        Usuario novo = Usuario.builder()
                .nome(request.nome().trim())
                .email(emailNormalizado)
                .senhaHash(passwordEncoder.encode(request.senha()))
                .perfil(PerfilUsuario.MEMBRO)
                .ativo(true)
                .build();

        Usuario salvo = usuarioRepository.save(novo);
        String jwt = jwtService.gerarToken(salvo);
        return AuthResponse.bearer(jwt, UsuarioResponse.from(salvo));
    }
}
