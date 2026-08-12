package com.clinicaestoque.service;

import com.clinicaestoque.dto.auth.LoginRequest;
import com.clinicaestoque.dto.auth.LoginResponse;
import com.clinicaestoque.entity.Usuario;
import com.clinicaestoque.exception.CredenciaisInvalidasException;
import com.clinicaestoque.repository.UsuarioRepository;
import com.clinicaestoque.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> {
                    log.warn("Tentativa de login com e-mail inexistente: {}", request.email());
                    return new CredenciaisInvalidasException("E-mail ou senha invalidos.");
                });

        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            log.warn("Tentativa de login em conta inativa: {}", usuario.getEmail());
            throw new CredenciaisInvalidasException("Usuario inativo. Contate o administrador.");
        }

        if (!passwordEncoder.matches(request.senha(), usuario.getSenha())) {
            log.warn("Tentativa de login com senha incorreta: {}", usuario.getEmail());
            throw new CredenciaisInvalidasException("E-mail ou senha invalidos.");
        }

        String token = jwtService.gerarToken(usuario.getEmail(), Map.of(
                "usuarioId", usuario.getId(),
                "role", usuario.getRole().name()
        ));

        log.info("Login realizado: {} (id={})", usuario.getEmail(), usuario.getId());

        return new LoginResponse(token, usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getRole().name());
    }
}
