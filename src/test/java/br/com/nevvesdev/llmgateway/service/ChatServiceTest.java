package br.com.nevvesdev.llmgateway.service;

import br.com.nevvesdev.llmgateway.provider.LlmProvider;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    @Test
    void deveDelegarAoProvedor() {
        LlmProvider provider = mock(LlmProvider.class);
        when(provider.generate("Olá")).thenReturn("Oi!");

        ChatService service = new ChatService(provider);

        assertThat(service.ask("Olá")).isEqualTo("Oi!");
    }
}