package br.com.nevvesdev.llmgateway.service;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import br.com.nevvesdev.llmgateway.observability.GatewayMetrics;
import br.com.nevvesdev.llmgateway.provider.LlmProvider;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    private LlmProvider provider;
    private SimpleMeterRegistry registry;
    private ChatService service;

    @BeforeEach
    void setUp() {
        provider = mock(LlmProvider.class);
        registry = new SimpleMeterRegistry();
        service = new ChatService(provider, new GatewayMetrics(registry));
    }

    @Test
    void deveDelegarAoProvedorERegistrarSucesso() {
        when(provider.generate("Olá")).thenReturn("Oi!");

        assertThat(service.ask("Olá")).isEqualTo("Oi!");
        assertThat(count("success")).isEqualTo(1);
    }

    @Test
    void deveRegistrarFalhaDoProvedor() {
        when(provider.generate("Olá")).thenThrow(new LlmProviderException("falha"));

        assertThatThrownBy(() -> service.ask("Olá")).isInstanceOf(LlmProviderException.class);
        assertThat(count("provider_error")).isEqualTo(1);
    }

    @Test
    void deveRegistrarLimiteDoProvedor() {
        when(provider.generate("Olá")).thenThrow(new LlmRateLimitException("cota", null));

        assertThatThrownBy(() -> service.ask("Olá")).isInstanceOf(LlmRateLimitException.class);
        assertThat(count("provider_rate_limited")).isEqualTo(1);
    }

    @Test
    void deveRegistrarErroInesperado() {
        when(provider.generate("Olá")).thenThrow(new IllegalStateException("erro"));

        assertThatThrownBy(() -> service.ask("Olá")).isInstanceOf(IllegalStateException.class);
        assertThat(count("error")).isEqualTo(1);
    }

    private long count(String outcome) {
        return registry.get("llm.gateway.requests").tag("outcome", outcome).timer().count();
    }
}