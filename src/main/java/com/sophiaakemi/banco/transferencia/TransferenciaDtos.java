package com.sophiaakemi.banco.transferencia;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class TransferenciaDtos {

    private TransferenciaDtos() {
    }

    public record TransferenciaRequest(
            @NotBlank(message = "Informe a conta de origem.") String contaOrigem,
            @NotBlank(message = "Informe a conta de destino.") String contaDestino,
            @NotNull(message = "Informe o valor.")
            @DecimalMin(value = "0.01", message = "O valor precisa ser maior que zero.")
            @DecimalMax(value = "1000000.00", message = "O valor máximo por operação é R$ 1.000.000,00.")
            @Digits(integer = 13, fraction = 2, message = "O valor pode ter no máximo 2 casas decimais.")
            BigDecimal valor,
            @Size(max = 140) String descricao) {
    }

    public record TransferenciaResponse(UUID id, String contaOrigem, String contaDestino, BigDecimal valor,
            BigDecimal saldoOrigemApos, String descricao, OffsetDateTime data, boolean repeticao) {

        static TransferenciaResponse de(Transferencia t, boolean repeticao) {
            return new TransferenciaResponse(t.getId(), t.getOrigem().getNumero(), t.getDestino().getNumero(),
                    t.getValor(), repeticao ? null : t.getOrigem().getSaldo(), t.getDescricao(), t.getCriadaEm(),
                    repeticao);
        }
    }
}
