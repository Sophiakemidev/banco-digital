package com.sophiaakemi.banco.integracao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AutenticacaoIT extends TesteDeIntegracao {

    @Test
    @DisplayName("cadastro devolve token e não expõe a senha")
    void cadastro() throws Exception {
        mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome":"Ana","cpf":"%s","email":"Ana@Exemplo.com","senha":"senha-segura-123"}"""
                        .formatted(cpfValido())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.cliente.email").value("ana@exemplo.com"))
                .andExpect(jsonPath("$.cliente.senha").doesNotExist())
                .andExpect(jsonPath("$.cliente.senhaHash").doesNotExist());
    }

    @Test
    @DisplayName("recusa CPF inválido, email inválido e senha curta, apontando cada campo")
    void validacao() throws Exception {
        mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome":"Ana","cpf":"12345678900","email":"nao-e-email","senha":"123"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"))
                .andExpect(jsonPath("$.campos.length()").value(3));
    }

    @Test
    @DisplayName("recusa email já cadastrado")
    void emailDuplicado() throws Exception {
        cadastrar("ana@exemplo.com");
        mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome":"Outra","cpf":"%s","email":"ana@exemplo.com","senha":"senha-segura-123"}"""
                        .formatted(cpfValido())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CADASTRO_DUPLICADO"));
    }

    @Test
    @DisplayName("login com senha errada responde 401 com mensagem genérica")
    void loginErrado() throws Exception {
        cadastrar("ana@exemplo.com");
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"ana@exemplo.com","senha":"senha-errada"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email ou senha incorretos."));
    }

    @Test
    @DisplayName("rotas protegidas exigem token válido")
    void semToken() throws Exception {
        mvc.perform(get("/contas")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
        mvc.perform(get("/contas").header("Authorization", "Bearer token-falso"))
                .andExpect(status().isUnauthorized());
    }
}
