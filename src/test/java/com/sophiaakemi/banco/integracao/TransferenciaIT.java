package com.sophiaakemi.banco.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TransferenciaIT extends TesteDeIntegracao {
    private String ana;
    private String contaAna;
    private String contaBruno;

    @BeforeEach
    void prepararContas() throws Exception {
        ana = cadastrar("ana@exemplo.com");
        contaAna = abrirConta(ana);
        depositar(ana, contaAna, "100.00");

        String bruno = cadastrar("bruno@exemplo.com");
        contaBruno = abrirConta(bruno);
        depositar(bruno, contaBruno, "50.00");
    }

    @Test
    @DisplayName("transferência de R$ 120,00 com saldo de R$ 100,00 é recusada e os dois saldos ficam intactos")
    void transferenciaSemSaldoNaoAlteraNada() throws Exception {
        int transacoesAntes = quantidade("transacoes");

        transferir(ana, "demo-120", contaAna, contaBruno, "120.00")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo").value("SALDO_INSUFICIENTE"))
                .andExpect(jsonPath("$.detail").value("Saldo insuficiente para realizar a operação."));

        assertThat(saldoNoBanco(contaAna)).isEqualByComparingTo("100.00");
        assertThat(saldoNoBanco(contaBruno)).isEqualByComparingTo("50.00");
        assertThat(quantidade("transferencias")).isZero();
        assertThat(quantidade("transacoes")).isEqualTo(transacoesAntes);
    }

    @Test
    @DisplayName("transferência aceita debita a origem, credita o destino e entra nos dois extratos")
    void transferenciaAceita() throws Exception {
        transferir(ana, "t-1", contaAna, contaBruno, "40.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoOrigemApos").value(60.00))
                .andExpect(jsonPath("$.repeticao").value(false));

        assertThat(saldoNoBanco(contaAna)).isEqualByComparingTo("60.00");
        assertThat(saldoNoBanco(contaBruno)).isEqualByComparingTo("90.00");
        extrato(ana, contaAna).andExpect(jsonPath("$.transacoes[0].tipo").value("TRANSFERENCIA_ENVIADA"));
    }

    @Test
    @DisplayName("reenviar a mesma Idempotency-Key devolve a transferência original sem debitar de novo")
    void transferenciaDuplicada() throws Exception {
        String primeira = transferir(ana, "pagamento-aluguel", contaAna, contaBruno, "30.00")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        String segunda = transferir(ana, "pagamento-aluguel", contaAna, contaBruno, "30.00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repeticao").value(true))
                .andReturn().getResponse().getContentAsString();

        assertThat((String) JsonPath.read(segunda, "$.id")).isEqualTo(JsonPath.read(primeira, "$.id"));
        assertThat(saldoNoBanco(contaAna)).isEqualByComparingTo("70.00");
        assertThat(quantidade("transferencias")).isEqualTo(1);
    }

    @Test
    @DisplayName("a mesma chave com outro valor é recusada com 409")
    void chaveReutilizada() throws Exception {
        transferir(ana, "chave-x", contaAna, contaBruno, "10.00").andExpect(status().isCreated());
        transferir(ana, "chave-x", contaAna, contaBruno, "20.00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CHAVE_IDEMPOTENCIA_REUTILIZADA"));
        assertThat(saldoNoBanco(contaAna)).isEqualByComparingTo("90.00");
    }

    @Test
    @DisplayName("exige o cabeçalho Idempotency-Key")
    void semChave() throws Exception {
        transferir(ana, null, contaAna, contaBruno, "10.00")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CHAVE_IDEMPOTENCIA_OBRIGATORIA"));
    }

    @Test
    @DisplayName("recusa transferência para a mesma conta e para conta inexistente")
    void destinosInvalidos() throws Exception {
        transferir(ana, "a", contaAna, contaAna, "10.00")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo").value("MESMA_CONTA"));
        transferir(ana, "b", contaAna, "99999999", "10.00")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("CONTA_DESTINO_NAO_ENCONTRADA"));
        assertThat(saldoNoBanco(contaAna)).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("não permite transferir a partir da conta de outro cliente")
    void origemDeOutroCliente() throws Exception {
        transferir(ana, "c", contaBruno, contaAna, "10.00").andExpect(status().isNotFound());
        assertThat(saldoNoBanco(contaBruno)).isEqualByComparingTo("50.00");
    }
}
