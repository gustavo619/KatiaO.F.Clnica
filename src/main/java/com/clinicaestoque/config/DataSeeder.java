package com.clinicaestoque.config;

import com.clinicaestoque.entity.Usuario;
import com.clinicaestoque.entity.enums.Role;
import com.clinicaestoque.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Garante que exista pelo menos um usuario ADMIN na primeira inicializacao,
 * usando as credenciais mostradas em login.html (configuraveis via env vars
 * ADMIN_NOME / ADMIN_EMAIL / ADMIN_SENHA).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-nome}")
    private String adminNome;

    @Value("${app.seed.admin-email}")
    private String adminEmail;

    @Value("${app.seed.admin-senha}")
    private String adminSenha;

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            Usuario admin = Usuario.builder()
                    .nome(adminNome)
                    .email(adminEmail)
                    .senha(passwordEncoder.encode(adminSenha))
                    .role(Role.ADMIN)
                    .ativo(true)
                    .build();
            usuarioRepository.save(admin);
            log.info("Usuario administrador criado automaticamente: {}", adminEmail);
        }
    }
}
