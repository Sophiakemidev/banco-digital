package com.sophiaakemi.banco.comum;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Dinheiro {
    public static final BigDecimal LIMITE_POR_OPERACAO = new BigDecimal("1000000.00");

    private Dinheiro() {
    }

    public static BigDecimal validar(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw ErroDeNegocio.valorInvalido("O valor precisa ser maior que zero.");
        }
        if (valor.stripTrailingZeros().scale() > 2) {
            throw ErroDeNegocio.valorInvalido("O valor pode ter no máximo 2 casas decimais.");
        }
        if (valor.compareTo(LIMITE_POR_OPERACAO) > 0) {
            throw ErroDeNegocio.valorInvalido("O valor máximo por operação é R$ 1.000.000,00.");
        }
        return valor.setScale(2, RoundingMode.UNNECESSARY);
    }
}
