package com.sophiaakemi.banco.auth;

import com.sophiaakemi.banco.auth.AuthDtos.CadastroRequest;
import com.sophiaakemi.banco.auth.AuthDtos.ClienteResponse;
import com.sophiaakemi.banco.auth.AuthDtos.LoginRequest;
import com.sophiaakemi.banco.auth.AuthDtos.TokenResponse;
import com.sophiaakemi.banco.cliente.Cliente;
import com.sophiaakemi.banco.cliente.ClienteRepository;
import com.sophiaakemi.banco.comum.ErroDeNegocio;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final ClienteRepository clientes;
    private final PasswordEncoder senhas;
    private final TokenService tokens;

    public AuthService(ClienteRepository clientes, PasswordEncoder senhas, TokenService tokens) {
        this.clientes = clientes;
        this.senhas = senhas;
        this.tokens = tokens;
    }

    @Transactional
    public TokenResponse cadastrar(CadastroRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (clientes.existsByEmail(email)) {
            throw ErroDeNegocio.cadastroDuplicado("email");
        }
        if (clientes.existsByCpf(req.cpf())) {
            throw ErroDeNegocio.cadastroDuplicado("CPF");
        }
        Cliente cliente = clientes.save(new Cliente(req.nome().trim(), req.cpf(), email, senhas.encode(req.senha())));
        return resposta(cliente);
    }

    @Transactional(readOnly = true)
    public TokenResponse entrar(LoginRequest req) {
        Cliente cliente = clientes.findByEmail(req.email().trim().toLowerCase(Locale.ROOT))
                .filter(c -> senhas.matches(req.senha(), c.getSenhaHash()))

                .orElseThrow(ErroDeNegocio::credenciaisInvalidas);
        return resposta(cliente);
    }

    private TokenResponse resposta(Cliente cliente) {
        return new TokenResponse(tokens.gerar(cliente), "Bearer", tokens.validadeEmSegundos(),
                new ClienteResponse(cliente.getId(), cliente.getNome(), cliente.getEmail()));
    }
}
