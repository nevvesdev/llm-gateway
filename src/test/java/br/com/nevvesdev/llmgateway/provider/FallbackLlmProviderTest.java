package br.com.nevvesdev.llmgateway.provider;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import br.com.nevvesdev.llmgateway.observability.GatewayMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FallbackLlmProviderTest {

    private static final String PROMPT = "Olá";

    private SimpleMeterRegistry registry;
    private GatewayMetrics metrics;
    private LlmProvider primary;
    private LlmProvider reserve;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new GatewayMetrics(registry);
        primary = mock(LlmProvider.class);
        reserve = mock(LlmProvider.class);
        when(primary.name()).thenReturn("principal");
        when(reserve.name()).thenReturn("reserva");
    }

    private FallbackLlmProvider fallback() {
        return new FallbackLlmProvider(List.of(primary, reserve), metrics);
    }

    private double fallbackCount() {
        return registry.get("llm.gateway.fallback")
                .tag("from", "principal")
                .tag("to", "reserva")
                .counter()
                .count();
    }

    @Test
    void deveUsarOPrincipalQuandoResponde() {
        when(primary.generate(PROMPT)).thenReturn("Oi do principal");

        assertThat(fallback().generate(PROMPT)).isEqualTo("Oi do principal");

        verify(reserve, never()).generate(anyString());
        assertThat(fallbackCount()).isZero();
    }

    @Test
    void deveCairParaReservaQuandoPrincipalFalha() {
        when(primary.generate(PROMPT)).thenThrow(new LlmProviderException("falha"));
        when(reserve.generate(PROMPT)).thenReturn("Oi da reserva");

        assertThat(fallback().generate(PROMPT)).isEqualTo("Oi da reserva");

        assertThat(fallbackCount()).isEqualTo(1.0);
    }

    @Test
    void deveCairParaReservaQuandoPrincipalEstouraCota() {
        when(primary.generate(PROMPT)).thenThrow(new LlmRateLimitException("cota", new RuntimeException()));
        when(reserve.generate(PROMPT)).thenReturn("Oi da reserva");

        assertThat(fallback().generate(PROMPT)).isEqualTo("Oi da reserva");

        assertThat(fallbackCount()).isEqualTo(1.0);
    }

    @Test
    void devePropagarUltimaFalhaQuandoTodosFalham() {
        when(primary.generate(PROMPT)).thenThrow(new LlmProviderException("falha principal"));
        when(reserve.generate(PROMPT)).thenThrow(new LlmProviderException("falha reserva"));

        assertThatThrownBy(() -> fallback().generate(PROMPT))
                .isInstanceOf(LlmProviderException.class)
                .hasMessage("falha reserva")
                .isInstanceOfSatisfying(LlmProviderException.class,
                        ex -> assertThat(ex.getSuppressed()).hasSize(1));
    }

    @Test
    void naoDeveAcionarFallbackParaErrosNaoMapeados() {
        when(primary.generate(PROMPT)).thenThrow(new IllegalStateException("bug"));

        assertThatThrownBy(() -> fallback().generate(PROMPT))
                .isInstanceOf(IllegalStateException.class);

        verify(reserve, never()).generate(anyString());
    }

    @Test
    void deveRejeitarListaVazia() {
        assertThatThrownBy(() -> new FallbackLlmProvider(List.of(), metrics))
                .isInstanceOf(IllegalArgumentException.class);
    }
}