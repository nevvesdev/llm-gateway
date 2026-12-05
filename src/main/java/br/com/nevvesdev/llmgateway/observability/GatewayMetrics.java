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

    private final MeterRegistry registry;

    public GatewayMetrics(MeterRegistry registry) {
        this.registry = registry;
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
        Counter.builder(CLIENT_RATE_LIMITED)
                .description("Requisições recusadas pelo limite por cliente")
                .register(registry)
                .increment();
    }
}