package br.com.nevvesdev.llmgateway.exception;

public class LlmRateLimitException extends LlmProviderException {

    public LlmRateLimitException(String message, Throwable cause) {
        super(message, cause);
    }
}