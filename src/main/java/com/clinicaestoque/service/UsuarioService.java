package com.clinicaestoque.service;

import com.clinicaestoque.dto.usuario.AlterarSenhaRequest;
import com.clinicaestoque.dto.usuario.UsuarioResponse;
import com.clinicaestoque.entity.Usuario;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                .map(u -> UsuarioResponse.builder()
                        .id(u.getId())
                        .nome(u.getNome())
                        .email(u.getEmail())
                        .role(u.getRole().name())
                        .build())
                .toList();
    }

    /**
     * Troca a senha do proprio usuario autenticado. Exige a senha atual
     * correta e nao permite que um usuario troque a senha de outro
     * (a nao ser ADMIN, que pode redefinir a senha de qualquer conta).
     */
    @Transactional
    public void alterarSenha(Long usuarioId, AlterarSenhaRequest dto) {
        Usuario alvo = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado."));

        Usuario logado = usuarioLogado();
        boolean ehOProprio = logado != null && logado.getId().equals(alvo.getId());
        boolean ehAdmin = logado != null && logado.getRole() == com.clinicaestoque.entity.enums.Role.ADMIN;

        if (!ehOProprio && !ehAdmin) {
            throw new AccessDeniedException("Voce so pode alterar a propria senha.");
        }

        // Admin redefinindo senha de outra conta nao precisa saber a senha atual dela;
        // o proprio usuario trocando a sua sim precisa confirmar a senha atual.
        if (ehOProprio && !passwordEncoder.matches(dto.senhaAtual(), alvo.getSenha())) {
            throw new NegocioException("Senha atual incorreta.");
        }

        alvo.setSenha(passwordEncoder.encode(dto.novaSenha()));
        usuarioRepository.save(alvo);
        log.info("Senha alterada para o usuario id={}", alvo.getId());
    }

    private Usuario usuarioLogado() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Usuario usuario) {
            return usuario;
        }
        return null;
    }
}

