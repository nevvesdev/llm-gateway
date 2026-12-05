package br.com.nevvesdev.llmgateway.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "gateway.rate-limit")
public record RateLimitProperties(
        @DefaultValue("10") int capacity,
        @DefaultValue("1m") Duration period
) {

    public RateLimitProperties {
        if (capacity <= 0) {
            throw new IllegalArgumentException("gateway.rate-limit.capacity deve ser maior que zero");
        }
        if (period == null || period.isZero() || period.isNegative()) {
            throw new IllegalArgumentException("gateway.rate-limit.period deve ser positivo");
        }
    }
}