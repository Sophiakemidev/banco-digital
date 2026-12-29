package com.sophiaakemi.banco.conta;

import com.sophiaakemi.banco.transacao.TipoTransacao;
import com.sophiaakemi.banco.transacao.Transacao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class ContaDtos {
    private ContaDtos() {
    }

    public record NovaContaRequest(@NotNull(message = "Informe o tipo da conta.") TipoConta tipo) {
    }

    public record OperacaoRequest(
            @NotNull(message = "Informe o valor.")
            @DecimalMin(value = "0.01", message = "O valor precisa ser maior que zero.")
            @DecimalMax(value = "1000000.00", message = "O valor máximo por operação é R$ 1.000.000,00.")
            @Digits(integer = 13, fraction = 2, message = "O valor pode ter no máximo 2 casas decimais.")
            BigDecimal valor,
            @Size(max = 140) String descricao) {
    }

    public record ContaResponse(String numero, String agencia, TipoConta tipo, BigDecimal saldo) {
        public static ContaResponse de(Conta conta) {
            return new ContaResponse(conta.getNumero(), conta.getAgencia(), conta.getTipo(), conta.getSaldo());
        }
    }

    public record SaldoResponse(String numero, BigDecimal saldo, OffsetDateTime consultadoEm) {
    }

    public record TransacaoResponse(Long id, TipoTransacao tipo, BigDecimal valor, BigDecimal saldoApos,
            String descricao, OffsetDateTime data) {
        public static TransacaoResponse de(Transacao t) {
            return new TransacaoResponse(t.getId(), t.getTipo(), t.getValor(), t.getSaldoApos(), t.getDescricao(),
                    t.getCriadaEm());
        }
    }

    public record ExtratoResponse(String numero, BigDecimal saldoAtual, List<TransacaoResponse> transacoes,
            int pagina, int totalPaginas, long totalTransacoes) {
    }
}
