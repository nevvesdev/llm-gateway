package br.com.nevvesdev.llmgateway.integration;

import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.ai.google.genai.api-key=chave-de-teste",
        "gateway.models.primary=modelo-principal",
        "gateway.models.fallback=modelo-reserva",
        "gateway.rate-limit.capacity=10",
        "gateway.rate-limit.period=1m"
})
@AutoConfigureMockMvc
class GatewayIntegrationTest {

    private static final String PRIMARY = "modelo-principal";
    private static final String RESERVE = "modelo-reserva";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private MeterRegistry meterRegistry;

    @MockitoBean
    private ChatClient chatClient;

    private GeminiStub gemini;

    @BeforeEach
    void setUp() {
        gemini = new GeminiStub(chatClient);
        Cache cache = cacheManager.getCache("llm-responses");
        assertThat(cache).isNotNull();
        cache.clear();
    }

    @Test
    void deveResponderChatDePontaAPonta() throws Exception {
        chat("10.0.0.1", "Explique RAG", null)
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.answer").value("resposta de " + PRIMARY));

        assertThat(gemini.calls()).containsExactly(PRIMARY);
    }

    @Test
    void deveReaproveitarRespostaEmCache() throws Exception {
        chat("10.0.0.2", "Pergunta repetida", null).andExpect(status().isOk());
        chat("10.0.0.2", "  Pergunta repetida  ", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("resposta de " + PRIMARY));

        assertThat(gemini.calls()).hasSize(1);
    }

    @Test
    void deveCairParaReservaQuandoPrincipalEstouraCota() throws Exception {
        gemini.failWith(PRIMARY, 429, "RESOURCE_EXHAUSTED");
        double acionamentosAntes = fallbackCount();

        chat("10.0.0.3", "Pergunta com fallback", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("resposta de " + RESERVE));

        assertThat(gemini.calls()).containsExactly(PRIMARY, RESERVE);
        assertThat(fallbackCount()).isEqualTo(acionamentosAntes + 1);
    }

    @Test
    void deveResponder502QuandoTodosOsModelosFalham() throws Exception {
        gemini.failWith(PRIMARY, 404, "NOT_FOUND");
        gemini.failWith(RESERVE, 404, "NOT_FOUND");

        chat("10.0.0.4", "Pergunta sem modelo", "req-teste-502")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Falha no provedor de LLM"))
                .andExpect(jsonPath("$.requestId").value("req-teste-502"));
    }

    @Test
    void deveResponder429QuandoTodosOsModelosEstouramCota() throws Exception {
        gemini.failWith(PRIMARY, 429, "RESOURCE_EXHAUSTED");
        gemini.failWith(RESERVE, 429, "RESOURCE_EXHAUSTED");

        chat("10.0.0.5", "Pergunta sem cota", null)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.title").value("Limite de uso excedido"));
    }

    @Test
    void deveLimitarRequisicoesPorCliente() throws Exception {
        double recusasAntes = clientRejections();

        for (int i = 0; i < 10; i++) {
            chat("10.0.0.6", "Pergunta do limite", null).andExpect(status().isOk());
        }

        chat("10.0.0.6", "Pergunta do limite", null)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.title").value("Limite de requisições excedido"));

        assertThat(clientRejections()).isEqualTo(recusasAntes + 1);
    }

    @Test
    void deveEcoarRequestIdRecebido() throws Exception {
        chat("10.0.0.7", "Pergunta com id", "meu-id-123")
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "meu-id-123"));
    }

    @Test
    void deveRejeitarMensagemEmBranco() throws Exception {
        chat("10.0.0.8", " ", null).andExpect(status().isBadRequest());

        assertThat(gemini.calls()).isEmpty();
    }

    private ResultActions chat(String ip, String message, String requestId) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/v1/chat")
                .with(remoteAddr(ip))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"" + message + "\"}");
        if (requestId != null) {
            request.header("X-Request-Id", requestId);
        }
        return mockMvc.perform(request);
    }

    private static RequestPostProcessor remoteAddr(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    private double fallbackCount() {
        return meterRegistry.get("llm.gateway.fallback")
                .tag("from", PRIMARY)
                .tag("to", RESERVE)
                .counter()
                .count();
    }

    private double clientRejections() {
        return meterRegistry.get("llm.gateway.client.rate.limited").counter().count();
    }
}