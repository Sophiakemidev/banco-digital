package com.sophiaakemi.banco.conta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sophiaakemi.banco.cliente.Cliente;
import com.sophiaakemi.banco.comum.ErroDeNegocio;
import com.sophiaakemi.banco.transacao.TipoTransacao;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ContaTest {
    private Conta contaComSaldo(String saldo) {
        Conta conta = new Conta("12345678", TipoConta.CORRENTE, new Cliente("Ana", "52998224725", "a@a.com", "x"));
        conta.depositar(new BigDecimal(saldo), "inicial");
        return conta;
    }

    @Test
    @DisplayName("depósito aumenta o saldo e registra o saldo após a operação")
    void deposito() {
        Conta conta = contaComSaldo("100.00");
        var transacao = conta.depositar(new BigDecimal("25.50"), "pix");

        assertThat(conta.getSaldo()).isEqualByComparingTo("125.50");
        assertThat(transacao.getTipo()).isEqualTo(TipoTransacao.DEPOSITO);
        assertThat(transacao.getSaldoApos()).isEqualByComparingTo("125.50");
    }

    @Test
    @DisplayName("saque com saldo suficiente diminui o saldo")
    void saque() {
        Conta conta = contaComSaldo("100.00");
        conta.sacar(new BigDecimal("100.00"), null);
        assertThat(conta.getSaldo()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("saque maior que o saldo é recusado e o saldo não muda")
    void saqueRecusado() {
        Conta conta = contaComSaldo("100.00");

        assertThatThrownBy(() -> conta.sacar(new BigDecimal("120.00"), null))
                .isInstanceOf(ErroDeNegocio.class)
                .hasMessage("Saldo insuficiente para realizar a operação.");
        assertThat(conta.getSaldo()).isEqualByComparingTo("100.00");
    }

    @ParameterizedTest(name = "valor {0} é recusado")
    @ValueSource(strings = {"0", "-10", "0.001", "1000000.01"})
    void valoresInvalidos(String valor) {
        Conta conta = contaComSaldo("100.00");
        assertThatThrownBy(() -> conta.depositar(new BigDecimal(valor), null)).isInstanceOf(ErroDeNegocio.class);
        assertThat(conta.getSaldo()).isEqualByComparingTo("100.00");
    }
}
