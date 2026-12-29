package com.sophiaakemi.banco.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SegurancaConfigTest {

    @Test
    @DisplayName("a API não inicia sem um segredo JWT forte")
    void exigeSegredo() {
        assertThatThrownBy(() -> new SegurancaConfig("")).hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new SegurancaConfig("curto-demais")).hasMessageContaining("JWT_SECRET");
        assertThatNoException().isThrownBy(() -> new SegurancaConfig("x".repeat(32)));
    }
}
