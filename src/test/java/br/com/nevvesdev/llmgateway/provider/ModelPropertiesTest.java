package br.com.nevvesdev.llmgateway.provider;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelPropertiesTest {

    @Test
    void deveAceitarModelosDiferentes() {
        ModelProperties properties = new ModelProperties("modelo-a", "modelo-b");

        assertThat(properties.primary()).isEqualTo("modelo-a");
        assertThat(properties.fallback()).isEqualTo("modelo-b");
    }

    @Test
    void deveRejeitarModeloPrincipalVazio() {
        assertThatThrownBy(() -> new ModelProperties(" ", "modelo-b"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveRejeitarModeloReservaVazio() {
        assertThatThrownBy(() -> new ModelProperties("modelo-a", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveRejeitarModelosIguais() {
        assertThatThrownBy(() -> new ModelProperties("modelo-a", "modelo-a"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}