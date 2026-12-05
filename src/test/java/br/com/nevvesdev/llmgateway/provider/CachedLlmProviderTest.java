package br.com.nevvesdev.llmgateway.provider;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = "spring.ai.google.genai.api-key=chave-de-teste")
class CachedLlmProviderTest {

    @Autowired
    private LlmProvider llmProvider;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private FallbackLlmProvider fallbackProvider;

    @BeforeEach
    void limparCache() {
        Cache cache = cacheManager.getCache("llm-responses");
        assertThat(cache).isNotNull();
        cache.clear();
    }

    @Test
    void deveReaproveitarRespostaParaPromptsIguais() {
        when(fallbackProvider.generate("Olá")).thenReturn("Oi!");

        assertThat(llmProvider.generate("Olá")).isEqualTo("Oi!");
        assertThat(llmProvider.generate("  Olá  ")).isEqualTo("Oi!");

        verify(fallbackProvider, times(1)).generate("Olá");
    }

    @Test
    void deveConsultarOProvedorParaPromptsDiferentes() {
        when(fallbackProvider.generate("A")).thenReturn("resposta A");
        when(fallbackProvider.generate("B")).thenReturn("resposta B");

        assertThat(llmProvider.generate("A")).isEqualTo("resposta A");
        assertThat(llmProvider.generate("B")).isEqualTo("resposta B");

        verify(fallbackProvider, times(1)).generate("A");
        verify(fallbackProvider, times(1)).generate("B");
    }

    @Test
    void naoDeveGuardarFalhasNoCache() {
        when(fallbackProvider.generate("Olá"))
                .thenThrow(new LlmProviderException("falha"))
                .thenReturn("Oi!");

        assertThatThrownBy(() -> llmProvider.generate("Olá"))
                .isInstanceOf(LlmProviderException.class);
        assertThat(llmProvider.generate("Olá")).isEqualTo("Oi!");

        verify(fallbackProvider, times(2)).generate("Olá");
    }
}