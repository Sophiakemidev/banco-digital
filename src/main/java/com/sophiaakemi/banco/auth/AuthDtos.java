package com.sophiaakemi.banco.auth;

import com.sophiaakemi.banco.cliente.Cpf;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record CadastroRequest(
            @NotBlank(message = "Informe o nome.") @Size(min = 2, max = 120) String nome,
            @NotBlank(message = "Informe o CPF.") @Cpf String cpf,
            @NotBlank(message = "Informe o email.") @Email(message = "Email inválido.") @Size(max = 200) String email,
            @NotBlank @Size(min = 8, max = 72, message = "A senha precisa ter entre 8 e 72 caracteres.") String senha) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String senha) {
    }

    public record ClienteResponse(Long id, String nome, String email) {
    }

    public record TokenResponse(String token, String tipo, long expiraEmSegundos, ClienteResponse cliente) {
    }
}
