package br.com.nevvesdev.llmgateway.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class GatewayMetrics {

    public static final String OUTCOME_SUCCESS = "success";
    public static final String OUTCOME_PROVIDER_RATE_LIMITED = "provider_rate_limited";
    public static final String OUTCOME_PROVIDER_ERROR = "provider_error";
    public static final String OUTCOME_ERROR = "error";

    private static final String REQUESTS = "llm.gateway.requests";
    private static final String CLIENT_RATE_LIMITED = "llm.gateway.client.rate.limited";
    private static final String FALLBACK = "llm.gateway.fallback";

    private final MeterRegistry registry;
    private final Counter clientRateLimited;

    public GatewayMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.clientRateLimited = Counter.builder(CLIENT_RATE_LIMITED)
                .description("Requisições recusadas pelo limite por cliente")
                .register(registry);
    }

    public Timer.Sample startRequest() {
        return Timer.start(registry);
    }

    public void stopRequest(Timer.Sample sample, String outcome) {
        sample.stop(Timer.builder(REQUESTS)
                .description("Duração das requisições de chat do gateway por resultado")
                .tag("outcome", outcome)
                .publishPercentileHistogram()
                .register(registry));
    }

    public void clientRateLimited() {
        clientRateLimited.increment();
    }

    public void prepareFallback(String from, String to) {
        fallbackCounter(from, to);
    }

    public void fallbackTriggered(String from, String to) {
        fallbackCounter(from, to).increment();
    }

    private Counter fallbackCounter(String from, String to) {
        return Counter.builder(FALLBACK)
                .description("Acionamentos do fallback entre modelos")
                .tag("from", from)
                .tag("to", to)
                .register(registry);
    }
}