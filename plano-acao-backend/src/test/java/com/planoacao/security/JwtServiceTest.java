package com.planoacao.security;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "segredo-de-teste-super-seguro-com-mais-de-32-bytes-2026";

    @Test
    void deveRejeitarChaveFracaComMenosDe32Bytes() {
        assertThatThrownBy(() -> new JwtService("curta", 3600000L, "plano-acao-api", "plano-acao-web"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void deveGerarEValidarTokenComIssuerEAudience() {
        JwtService jwtService = new JwtService(SECRET, 3600000L, "plano-acao-api", "plano-acao-web");
        Usuario usuario = Usuario.builder()
                .id(UUID.randomUUID())
                .nome("Teste")
                .email("teste@planoacao.local")
                .perfil(PerfilUsuario.GESTOR)
                .build();

        String token = jwtService.gerarToken(usuario);
        assertThat(jwtService.tokenValido(token)).isTrue();
        assertThat(jwtService.extrairEmail(token)).isEqualTo("teste@planoacao.local");

        // Token com assinatura adulterada deve ser rejeitado
        String[] partes = token.split("\\.");
        char charAlterado = partes[2].charAt(0) == 'A' ? 'B' : 'A';
        String tokenAdulterado = partes[0] + "." + partes[1] + "." + charAlterado + partes[2].substring(1);
        assertThat(jwtService.tokenValido(tokenAdulterado)).isFalse();

        // Serviço com issuer diferente deve rejeitar o token
        JwtService outroIssuer = new JwtService(SECRET, 3600000L, "outro-issuer", "plano-acao-web");
        assertThat(outroIssuer.tokenValido(token)).isFalse();
    }
}
