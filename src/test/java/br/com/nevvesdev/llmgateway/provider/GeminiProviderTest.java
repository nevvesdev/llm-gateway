package br.com.nevvesdev.llmgateway.provider;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import com.google.genai.errors.ClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeminiProviderTest {

    private ChatClient chatClient;
    private GeminiProvider provider;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        provider = new GeminiProvider(chatClient);
    }

    @Test
    void deveRetornarConteudoDoModelo() {
        when(chatClient.prompt().user(anyString()).call().content()).thenReturn("Oi!");

        assertThat(provider.generate("Olá")).isEqualTo("Oi!");
    }

    @Test
    void deveTraduzirErro429EmLimiteExcedido() {
        when(chatClient.prompt().user(anyString()).call().content())
                .thenThrow(new RuntimeException("Failed to generate content",
                        new ClientException(429, "RESOURCE_EXHAUSTED", "cota")));

        assertThatThrownBy(() -> provider.generate("Olá"))
                .isInstanceOf(LlmRateLimitException.class);
    }

    @Test
    void deveTraduzirOutrosErrosDaApiEmFalhaDeProvedor() {
        when(chatClient.prompt().user(anyString()).call().content())
                .thenThrow(new RuntimeException("Failed to generate content",
                        new ClientException(404, "NOT_FOUND", "modelo")));

        assertThatThrownBy(() -> provider.generate("Olá"))
                .isExactlyInstanceOf(LlmProviderException.class);
    }

    @Test
    void deveFalharQuandoRespostaVazia() {
        when(chatClient.prompt().user(anyString()).call().content()).thenReturn(" ");

        assertThatThrownBy(() -> provider.generate("Olá"))
                .isExactlyInstanceOf(LlmProviderException.class);
    }
}