package com.sophiaakemi.banco.cliente;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CpfValidatorTest {
    @ParameterizedTest(name = "{0} é válido")
    @ValueSource(strings = {"52998224725", "11144477735"})
    void validos(String cpf) {
        assertThat(CpfValidator.ehValido(cpf)).isTrue();
    }

    @ParameterizedTest(name = "CPF da demonstração {0} é inválido de propósito")
    @ValueSource(strings = {"12345678900", "98765432199"})
    void cpfsDaDemonstracaoNaoSaoReais(String cpf) {
        assertThat(CpfValidator.ehValido(cpf)).isFalse();
    }

    @ParameterizedTest(name = "{0} é inválido")
    @ValueSource(strings = {"52998224726", "11111111111", "123", "5299822472a", ""})
    void invalidos(String cpf) {
        assertThat(CpfValidator.ehValido(cpf)).isFalse();
    }
}
