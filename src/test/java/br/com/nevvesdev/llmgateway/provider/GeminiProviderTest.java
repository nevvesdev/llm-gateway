package br.com.nevvesdev.llmgateway.provider;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import com.google.genai.errors.ClientException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.OngoingStubbing;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeminiProviderTest {

    private static final String MODEL = "gemini-teste";

    private ChatClient chatClient;
    private GeminiProvider provider;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        provider = new GeminiProvider(chatClient, MODEL);
    }

    private static GoogleGenAiChatOptions.Builder comModelo() {
        return argThat(options -> MODEL.equals(options.build().getModel()));
    }

    private OngoingStubbing<String> conteudo() {
        return when(chatClient.prompt().user(anyString()).options(comModelo()).call().content());
    }

    @Test
    void deveExporONomeDoModelo() {
        assertThat(provider.name()).isEqualTo(MODEL);
    }

    @Test
    void deveRetornarConteudoDoModeloConfigurado() {
        conteudo().thenReturn("Oi!");

        assertThat(provider.generate("Olá")).isEqualTo("Oi!");
    }

    @Test
    void deveTraduzirErro429EmLimiteExcedido() {
        conteudo().thenThrow(new RuntimeException("Failed to generate content",
                new ClientException(429, "RESOURCE_EXHAUSTED", "cota")));

        assertThatThrownBy(() -> provider.generate("Olá"))
                .isInstanceOf(LlmRateLimitException.class);
    }

    @Test
    void deveTraduzirOutrosErrosDaApiEmFalhaDeProvedor() {
        conteudo().thenThrow(new RuntimeException("Failed to generate content",
                new ClientException(404, "NOT_FOUND", "modelo")));

        assertThatThrownBy(() -> provider.generate("Olá"))
                .isExactlyInstanceOf(LlmProviderException.class);
    }

    @Test
    void deveFalharQuandoRespostaVazia() {
        conteudo().thenReturn(" ");

        assertThatThrownBy(() -> provider.generate("Olá"))
                .isExactlyInstanceOf(LlmProviderException.class);
    }
}