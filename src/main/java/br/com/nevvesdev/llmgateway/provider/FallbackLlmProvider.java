package br.com.nevvesdev.llmgateway.provider;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.observability.GatewayMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class FallbackLlmProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(FallbackLlmProvider.class);

    private final List<LlmProvider> providers;
    private final GatewayMetrics metrics;

    public FallbackLlmProvider(List<LlmProvider> providers, GatewayMetrics metrics) {
        if (providers == null || providers.isEmpty()) {
            throw new IllegalArgumentException("É necessário ao menos um provedor");
        }
        this.providers = List.copyOf(providers);
        this.metrics = metrics;
        for (int i = 0; i < this.providers.size() - 1; i++) {
            metrics.prepareFallback(this.providers.get(i).name(), this.providers.get(i + 1).name());
        }
    }

    @Override
    public String generate(String prompt) {
        LlmProvider previous = null;
        LlmProviderException failure = null;
        for (LlmProvider current : providers) {
            if (previous != null) {
                log.warn("Provedor {} falhou: {}. Acionando fallback para {}",
                        previous.name(), failure.getMessage(), current.name());
                metrics.fallbackTriggered(previous.name(), current.name());
            }
            try {
                return current.generate(prompt);
            } catch (LlmProviderException ex) {
                if (failure != null) {
                    ex.addSuppressed(failure);
                }
                failure = ex;
                previous = current;
            }
        }
        throw failure;
    }
}