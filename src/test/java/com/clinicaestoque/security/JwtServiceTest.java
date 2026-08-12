package com.clinicaestoque.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SEGREDO = "c2VjcmV0LWRlLXRlc3RlLWNsaW5pY2EtZXN0b3F1ZS1uYW8tdXNhci1lbS1wcm9kdWNhbw==";

    private JwtService jwtService;

    @BeforeEach
    void configurar() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", SEGREDO);
        ReflectionTestUtils.setField(jwtService, "expirationMs", 7_200_000L);
    }

    @Test
    void deveGerarTokenEExtrairOEmailCorretamente() {
        String token = jwtService.gerarToken("usuario@clinica.com", Map.of("role", "ADMIN"));

        assertThat(token).isNotBlank();
        assertThat(jwtService.extrairEmail(token)).isEqualTo("usuario@clinica.com");
    }

    @Test
    void tokenValidoDeveSerAceitoParaOMesmoEmail() {
        String token = jwtService.gerarToken("usuario@clinica.com", Map.of());
        assertThat(jwtService.tokenValido(token, "usuario@clinica.com")).isTrue();
    }

    @Test
    void tokenValidoDeveRejeitarEmailDiferente() {
        String token = jwtService.gerarToken("usuario@clinica.com", Map.of());
        assertThat(jwtService.tokenValido(token, "outro@clinica.com")).isFalse();
    }

    @Test
    void tokenExpiradoDeveLancarExcecaoAoSerLido() throws InterruptedException {
        ReflectionTestUtils.setField(jwtService, "expirationMs", 1L);
        String token = jwtService.gerarToken("usuario@clinica.com", Map.of());
        Thread.sleep(5);

        assertThatThrownBy(() -> jwtService.extrairEmail(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenComAssinaturaDeOutroSegredoDeveSerRejeitado() {
        JwtService outroServico = new JwtService();
        ReflectionTestUtils.setField(outroServico, "secret", "b3V0cm8tc2VncmVkby1jb21wbGV0YW1lbnRlLWRpZmVyZW50ZS1hcXVp");
        ReflectionTestUtils.setField(outroServico, "expirationMs", 7_200_000L);

        String tokenAssinadoComOutroSegredo = outroServico.gerarToken("usuario@clinica.com", Map.of());

        assertThatThrownBy(() -> jwtService.extrairEmail(tokenAssinadoComOutroSegredo))
                .isInstanceOf(SignatureException.class);
    }
}
