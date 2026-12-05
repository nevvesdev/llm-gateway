package br.com.nevvesdev.llmgateway.ratelimit;

import br.com.nevvesdev.llmgateway.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientRateLimiterTest {

    @Test
    void deveBloquearAposEsgotarACapacidade() {
        ClientRateLimiter limiter = new ClientRateLimiter(new RateLimitProperties(2, Duration.ofMinutes(1)));

        limiter.check("cliente-a");
        limiter.check("cliente-a");

        assertThatThrownBy(() -> limiter.check("cliente-a"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void deveIsolarOsLimitesPorCliente() {
        ClientRateLimiter limiter = new ClientRateLimiter(new RateLimitProperties(1, Duration.ofMinutes(1)));

        limiter.check("cliente-a");
        limiter.check("cliente-b");

        assertThatThrownBy(() -> limiter.check("cliente-a"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void deveInformarTempoDeEspera() {
        ClientRateLimiter limiter = new ClientRateLimiter(new RateLimitProperties(1, Duration.ofMinutes(1)));

        limiter.check("cliente-a");

        assertThatThrownBy(() -> limiter.check("cliente-a"))
                .isInstanceOfSatisfying(RateLimitExceededException.class,
                        ex -> assertThat(ex.retryAfterSeconds()).isPositive());
    }

    @Test
    void deveRejeitarConfiguracaoInvalida() {
        assertThatThrownBy(() -> new RateLimitProperties(0, Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimitProperties(5, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}