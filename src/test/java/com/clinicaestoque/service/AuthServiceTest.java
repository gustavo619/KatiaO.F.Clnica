package com.clinicaestoque.service;

import com.clinicaestoque.dto.auth.LoginRequest;
import com.clinicaestoque.dto.auth.LoginResponse;
import com.clinicaestoque.entity.Usuario;
import com.clinicaestoque.entity.enums.Role;
import com.clinicaestoque.exception.CredenciaisInvalidasException;
import com.clinicaestoque.repository.UsuarioRepository;
import com.clinicaestoque.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private Usuario usuarioAtivo;

    @BeforeEach
    void configurar() {
        usuarioAtivo = Usuario.builder()
                .id(1L)
                .nome("Katia Oliveira")
                .email("katia@clinica.com")
                .senha("$hash-bcrypt-simulado")
                .role(Role.ADMIN)
                .ativo(true)
                .build();
    }

    @Test
    void loginComCredenciaisCorretasDeveRetornarTokenEDadosDoUsuario() {
        when(usuarioRepository.findByEmailIgnoreCase("katia@clinica.com")).thenReturn(Optional.of(usuarioAtivo));
        when(passwordEncoder.matches("SenhaCorreta1", usuarioAtivo.getSenha())).thenReturn(true);
        when(jwtService.gerarToken(anyString(), any())).thenReturn("token-jwt-fake");

        LoginResponse resposta = authService.login(new LoginRequest("katia@clinica.com", "SenhaCorreta1"));

        assertThat(resposta.token()).isEqualTo("token-jwt-fake");
        assertThat(resposta.usuarioId()).isEqualTo(1L);
        assertThat(resposta.nome()).isEqualTo("Katia Oliveira");
        assertThat(resposta.role()).isEqualTo("ADMIN");
    }

    @Test
    void loginComSenhaIncorretaDeveLancarCredenciaisInvalidas() {
        when(usuarioRepository.findByEmailIgnoreCase("katia@clinica.com")).thenReturn(Optional.of(usuarioAtivo));
        when(passwordEncoder.matches("SenhaErrada", usuarioAtivo.getSenha())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("katia@clinica.com", "SenhaErrada")))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void loginComEmailInexistenteDeveLancarCredenciaisInvalidas() {
        when(usuarioRepository.findByEmailIgnoreCase("naoexiste@clinica.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("naoexiste@clinica.com", "QualquerSenha1")))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void loginComUsuarioInativoDeveLancarCredenciaisInvalidas() {
        usuarioAtivo.setAtivo(false);
        when(usuarioRepository.findByEmailIgnoreCase("katia@clinica.com")).thenReturn(Optional.of(usuarioAtivo));

        assertThatThrownBy(() -> authService.login(new LoginRequest("katia@clinica.com", "SenhaCorreta1")))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }
}
