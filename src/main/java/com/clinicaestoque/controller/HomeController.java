package com.clinicaestoque.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.view.RedirectView;

/**
 * Ao acessar a raiz do site (ex.: http://localhost:8080/), manda direto
 * para a tela de login do frontend, que agora e servido junto com a API
 * (arquivos estaticos em src/main/resources/static).
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public RedirectView raiz() {
        return new RedirectView("/login.html");
    }
}
