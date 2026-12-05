package br.com.nevvesdev.llmgateway.provider;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class CachedLlmProvider implements LlmProvider {

    private final GeminiProvider delegate;

    public CachedLlmProvider(GeminiProvider delegate) {
        this.delegate = delegate;
    }

    @Override
    @Cacheable(cacheNames = "llm-responses", key = "#prompt.strip()")
    public String generate(String prompt) {
        return delegate.generate(prompt.strip());
    }
}