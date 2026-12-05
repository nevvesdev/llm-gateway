package br.com.nevvesdev.llmgateway.ratelimit;

import br.com.nevvesdev.llmgateway.exception.RateLimitExceededException;
import br.com.nevvesdev.llmgateway.observability.GatewayMetrics;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ClientRateLimiter {

    private final RateLimitProperties properties;
    private final GatewayMetrics metrics;
    private final Cache<String, Bucket> buckets;

    public ClientRateLimiter(RateLimitProperties properties, GatewayMetrics metrics) {
        this.properties = properties;
        this.metrics = metrics;
        this.buckets = Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterAccess(properties.period().multipliedBy(2))
                .build();
    }

    public void check(String clientId) {
        Bucket bucket = buckets.get(clientId, key -> newBucket());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            metrics.clientRateLimited();
            throw new RateLimitExceededException(Duration.ofNanos(probe.getNanosToWaitForRefill()));
        }
    }

    private Bucket newBucket() {
        return Bucket.builder()
                .addLimit(limit -> limit
                        .capacity(properties.capacity())
                        .refillGreedy(properties.capacity(), properties.period()))
                .build();
    }
}