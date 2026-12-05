package br.com.nevvesdev.llmgateway.api;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import br.com.nevvesdev.llmgateway.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    private static final String URL = "/api/v1/chat";
    private static final String BODY = "{\"message\":\"Olá\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    void deveRetornarRespostaDoModelo() throws Exception {
        when(chatService.ask("Olá")).thenReturn("Oi!");

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Oi!"));
    }

    @Test
    void deveRejeitarMensagemEmBranco() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(chatService);
    }

    @Test
    void deveRetornar429QuandoProvedorLimitaUso() throws Exception {
        when(chatService.ask("Olá")).thenThrow(new LlmRateLimitException("cota", null));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.title").value("Limite de uso excedido"));
    }

    @Test
    void deveRetornar502QuandoProvedorFalha() throws Exception {
        when(chatService.ask("Olá")).thenThrow(new LlmProviderException("falha"));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Falha no provedor de LLM"));
    }

    @Test
    void deveRetornar500SemVazarDetalhesEmErroInesperado() throws Exception {
        when(chatService.ask("Olá")).thenThrow(new IllegalStateException("detalhe interno"));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Ocorreu um erro inesperado."));
    }
}