package br.com.nevvesdev.llmgateway.service;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import br.com.nevvesdev.llmgateway.observability.GatewayMetrics;
import br.com.nevvesdev.llmgateway.provider.LlmProvider;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final LlmProvider llmProvider;
    private final GatewayMetrics metrics;

    public ChatService(LlmProvider llmProvider, GatewayMetrics metrics) {
        this.llmProvider = llmProvider;
        this.metrics = metrics;
    }

    public String ask(String message) {
        Timer.Sample sample = metrics.startRequest();
        String outcome = GatewayMetrics.OUTCOME_SUCCESS;
        try {
            return llmProvider.generate(message);
        } catch (LlmRateLimitException ex) {
            outcome = GatewayMetrics.OUTCOME_PROVIDER_RATE_LIMITED;
            throw ex;
        } catch (LlmProviderException ex) {
            outcome = GatewayMetrics.OUTCOME_PROVIDER_ERROR;
            throw ex;
        } catch (RuntimeException ex) {
            outcome = GatewayMetrics.OUTCOME_ERROR;
            throw ex;
        } finally {
            metrics.stopRequest(sample, outcome);
        }
    }
}