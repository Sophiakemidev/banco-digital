package com.sophiaakemi.banco.integracao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class TesteDeIntegracao {
    private static final AtomicInteger SEQUENCIA = new AtomicInteger(100_000_000);

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void limparBanco() {
        jdbc.execute("TRUNCATE transacoes, transferencias, contas, clientes RESTART IDENTITY CASCADE");
    }

    protected String cadastrar(String email) throws Exception {
        String corpo = """
                {"nome":"Cliente Teste","cpf":"%s","email":"%s","senha":"senha-segura-123"}
                """.formatted(cpfValido(), email);
        String resposta = mvc.perform(post("/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    protected String abrirConta(String token) throws Exception {
        String resposta = mvc.perform(post("/contas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tipo\":\"CORRENTE\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.numero");
    }

    protected ResultActions depositar(String token, String conta, String valor) throws Exception {
        return mvc.perform(post("/contas/{n}/depositos", conta).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"valor\":" + valor + "}"));
    }

    protected ResultActions sacar(String token, String conta, String valor) throws Exception {
        return mvc.perform(post("/contas/{n}/saques", conta).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"valor\":" + valor + "}"));
    }

    protected ResultActions transferir(String token, String chave, String origem, String destino, String valor)
            throws Exception {
        var requisicao = post("/transferencias").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"contaOrigem":"%s","contaDestino":"%s","valor":%s}""".formatted(origem, destino, valor));
        if (chave != null) {
            requisicao.header("Idempotency-Key", chave);
        }
        return mvc.perform(requisicao);
    }

    protected ResultActions extrato(String token, String conta) throws Exception {
        return mvc.perform(get("/contas/{n}/extrato", conta).header("Authorization", "Bearer " + token));
    }

    protected BigDecimal saldoNoBanco(String conta) {
        return jdbc.queryForObject("select saldo from contas where numero = ?", BigDecimal.class, conta);
    }

    protected int quantidade(String tabela) {
        return jdbc.queryForObject("select count(*) from " + tabela, Integer.class);
    }

    protected static String cpfValido() {
        String base = String.valueOf(SEQUENCIA.incrementAndGet()).substring(0, 9);
        int d1 = digito(base, 10);
        int d2 = digito(base + d1, 11);
        return base + d1 + d2;
    }

    private static int digito(String numeros, int peso) {
        int soma = 0;
        for (char c : numeros.toCharArray()) {
            soma += (c - '0') * peso--;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
