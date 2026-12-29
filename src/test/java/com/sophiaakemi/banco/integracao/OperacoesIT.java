package com.sophiaakemi.banco.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OperacoesIT extends TesteDeIntegracao {

    @Test
    @DisplayName("depósito e saque atualizam o saldo e aparecem no extrato, do mais recente ao mais antigo")
    void depositoSaqueExtrato() throws Exception {
        String token = cadastrar("ana@exemplo.com");
        String conta = abrirConta(token);

        depositar(token, conta, "150.00").andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoApos").value(150.00));
        sacar(token, conta, "30.25").andExpect(status().isCreated());

        mvc.perform(get("/contas/{n}/saldo", conta).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.saldo").value(119.75));
        extrato(token, conta)
                .andExpect(jsonPath("$.totalTransacoes").value(2))
                .andExpect(jsonPath("$.transacoes[0].tipo").value("SAQUE"))
                .andExpect(jsonPath("$.transacoes[1].tipo").value("DEPOSITO"));
    }

    @Test
    @DisplayName("saque maior que o saldo é recusado com 422 e não altera nada")
    void saqueSemSaldo() throws Exception {
        String token = cadastrar("ana@exemplo.com");
        String conta = abrirConta(token);
        depositar(token, conta, "100.00");

        sacar(token, conta, "100.01")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.codigo").value("SALDO_INSUFICIENTE"));

        assertThat(saldoNoBanco(conta)).isEqualByComparingTo("100.00");
        assertThat(quantidade("transacoes")).isEqualTo(1);
    }

    @Test
    @DisplayName("recusa valores zerados, negativos ou com mais de 2 casas decimais")
    void valoresInvalidos() throws Exception {
        String token = cadastrar("ana@exemplo.com");
        String conta = abrirConta(token);

        for (String valor : new String[] {"0", "-5", "10.999"}) {
            depositar(token, conta, valor).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos[0].campo").value("valor"));
        }
        assertThat(saldoNoBanco(conta)).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("um cliente não consegue ver nem movimentar a conta de outro")
    void controleDeAcesso() throws Exception {
        String ana = cadastrar("ana@exemplo.com");
        String contaAna = abrirConta(ana);
        depositar(ana, contaAna, "100.00");
        String bruno = cadastrar("bruno@exemplo.com");

        mvc.perform(get("/contas/{n}/saldo", contaAna).header("Authorization", "Bearer " + bruno))
                .andExpect(status().isNotFound());
        extrato(bruno, contaAna).andExpect(status().isNotFound());
        sacar(bruno, contaAna, "10.00").andExpect(status().isNotFound());
        mvc.perform(get("/contas").header("Authorization", "Bearer " + bruno))
                .andExpect(jsonPath("$.length()").value(0));

        assertThat(saldoNoBanco(contaAna)).isEqualByComparingTo("100.00");
    }
}
