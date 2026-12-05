package br.com.nevvesdev.llmgateway.observability;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

    private RequestIdFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private AtomicReference<String> idDuranteARequisicao;

    @BeforeEach
    void setUp() {
        filter = new RequestIdFilter();
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        idDuranteARequisicao = new AtomicReference<>();
    }

    private void executar() throws Exception {
        filter.doFilter(request, response,
                (req, res) -> idDuranteARequisicao.set(MDC.get(RequestIdFilter.MDC_KEY)));
    }

    @Test
    void deveGerarIdQuandoAusente() throws Exception {
        executar();

        String header = response.getHeader(RequestIdFilter.HEADER);
        assertThat(header).isNotBlank();
        assertThat(idDuranteARequisicao.get()).isEqualTo(header);
    }

    @Test
    void deveReaproveitarIdValido() throws Exception {
        request.addHeader(RequestIdFilter.HEADER, "meu-teste_123");

        executar();

        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo("meu-teste_123");
        assertThat(idDuranteARequisicao.get()).isEqualTo("meu-teste_123");
    }

    @Test
    void deveDescartarIdInvalido() throws Exception {
        request.addHeader(RequestIdFilter.HEADER, "id invalido <script>");

        executar();

        String header = response.getHeader(RequestIdFilter.HEADER);
        assertThat(header).isNotBlank().isNotEqualTo("id invalido <script>");
    }

    @Test
    void deveLimparOMdcAoFinal() throws Exception {
        executar();

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }
}