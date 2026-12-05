package br.com.nevvesdev.llmgateway.config;

import br.com.nevvesdev.llmgateway.observability.GatewayMetrics;
import br.com.nevvesdev.llmgateway.provider.FallbackLlmProvider;
import br.com.nevvesdev.llmgateway.provider.GeminiProvider;
import br.com.nevvesdev.llmgateway.provider.ModelProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@EnableConfigurationProperties(ModelProperties.class)
public class ProviderConfig {

    @Bean
    FallbackLlmProvider fallbackLlmProvider(ChatClient chatClient, ModelProperties models, GatewayMetrics metrics) {
        return new FallbackLlmProvider(List.of(
                new GeminiProvider(chatClient, models.primary()),
                new GeminiProvider(chatClient, models.fallback())), metrics);
    }
}