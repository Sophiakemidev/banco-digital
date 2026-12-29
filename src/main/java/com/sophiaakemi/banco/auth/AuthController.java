package com.sophiaakemi.banco.auth;

import com.sophiaakemi.banco.auth.AuthDtos.CadastroRequest;
import com.sophiaakemi.banco.auth.AuthDtos.LoginRequest;
import com.sophiaakemi.banco.auth.AuthDtos.TokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um cliente fictício e devolve o token de acesso")
    public TokenResponse cadastrar(@Valid @RequestBody CadastroRequest req) {
        return service.cadastrar(req);
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica e devolve o token de acesso")
    public TokenResponse entrar(@Valid @RequestBody LoginRequest req) {
        return service.entrar(req);
    }
}
