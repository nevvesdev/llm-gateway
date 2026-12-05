package br.com.nevvesdev.llmgateway.ratelimit;

import br.com.nevvesdev.llmgateway.exception.RateLimitExceededException;
import br.com.nevvesdev.llmgateway.observability.GatewayMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientRateLimiterTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private ClientRateLimiter limiter(int capacity) {
        return new ClientRateLimiter(
                new RateLimitProperties(capacity, Duration.ofMinutes(1)),
                new GatewayMetrics(registry));
    }

    @Test
    void deveBloquearAposEsgotarACapacidade() {
        ClientRateLimiter limiter = limiter(2);

        limiter.check("cliente-a");
        limiter.check("cliente-a");

        assertThatThrownBy(() -> limiter.check("cliente-a"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void deveIsolarOsLimitesPorCliente() {
        ClientRateLimiter limiter = limiter(1);

        limiter.check("cliente-a");
        limiter.check("cliente-b");

        assertThatThrownBy(() -> limiter.check("cliente-a"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void deveInformarTempoDeEspera() {
        ClientRateLimiter limiter = limiter(1);

        limiter.check("cliente-a");

        assertThatThrownBy(() -> limiter.check("cliente-a"))
                .isInstanceOfSatisfying(RateLimitExceededException.class,
                        ex -> assertThat(ex.retryAfterSeconds()).isPositive());
    }

    @Test
    void deveContarRecusasNaMetrica() {
        ClientRateLimiter limiter = limiter(1);

        limiter.check("cliente-a");
        assertThatThrownBy(() -> limiter.check("cliente-a"))
                .isInstanceOf(RateLimitExceededException.class);

        assertThat(registry.get("llm.gateway.client.rate.limited").counter().count()).isEqualTo(1.0);
    }

    @Test
    void deveRejeitarConfiguracaoInvalida() {
        assertThatThrownBy(() -> new RateLimitProperties(0, Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimitProperties(5, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}