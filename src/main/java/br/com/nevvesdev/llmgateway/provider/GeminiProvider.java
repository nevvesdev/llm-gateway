package br.com.nevvesdev.llmgateway.provider;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import com.google.genai.errors.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.http.HttpStatus;

public class GeminiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiProvider.class);

    private final ChatClient chatClient;
    private final String model;

    public GeminiProvider(ChatClient chatClient, String model) {
        this.chatClient = chatClient;
        this.model = model;
    }

    @Override
    public String name() {
        return model;
    }

    @Override
    public String generate(String prompt) {
        String content;
        try {
            content = chatClient.prompt()
                    .user(prompt)
                    .options(GoogleGenAiChatOptions.builder().model(model))
                    .call()
                    .content();
        } catch (RuntimeException ex) {
            throw translate(ex);
        }
        if (content == null || content.isBlank()) {
            throw new LlmProviderException("O provedor gemini retornou uma resposta vazia");
        }
        return content;
    }

    private LlmProviderException translate(RuntimeException ex) {
        ApiException apiException = findApiException(ex);
        if (apiException == null) {
            log.error("Falha inesperada ao chamar o provedor gemini com o modelo {}", model, ex);
            return new LlmProviderException("Falha inesperada ao chamar o provedor gemini", ex);
        }
        log.warn("Provedor gemini respondeu com erro: model={} code={} status={}",
                model, apiException.code(), apiException.status());
        String message = "Provedor gemini respondeu com erro " + apiException.code();
        if (apiException.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
            return new LlmRateLimitException(message, ex);
        }
        return new LlmProviderException(message, ex);
    }

    private ApiException findApiException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ApiException apiException) {
                return apiException;
            }
            current = current.getCause();
        }
        return null;
    }
}