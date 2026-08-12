package com.clinicaestoque.controller;

import com.clinicaestoque.dto.auth.LoginRequest;
import com.clinicaestoque.dto.auth.LoginResponse;
import com.clinicaestoque.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
