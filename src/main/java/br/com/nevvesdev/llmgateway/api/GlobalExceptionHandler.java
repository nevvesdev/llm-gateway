package br.com.nevvesdev.llmgateway.api;

import br.com.nevvesdev.llmgateway.exception.LlmProviderException;
import br.com.nevvesdev.llmgateway.exception.LlmRateLimitException;
import br.com.nevvesdev.llmgateway.exception.RateLimitExceededException;
import br.com.nevvesdev.llmgateway.observability.RequestIdFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleClientRateLimit(RateLimitExceededException ex) {
        long seconds = ex.retryAfterSeconds();
        ProblemDetail problem = problem(
                HttpStatus.TOO_MANY_REQUESTS,
                "Limite de requisições excedido",
                "Você excedeu o limite de requisições. Tente novamente em " + seconds + " segundos.");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds))
                .body(problem);
    }

    @ExceptionHandler(LlmRateLimitException.class)
    public ProblemDetail handleRateLimit(LlmRateLimitException ex) {
        return problem(
                HttpStatus.TOO_MANY_REQUESTS,
                "Limite de uso excedido",
                "O provedor de LLM atingiu o limite de uso. Tente novamente em instantes.");
    }

    @ExceptionHandler(LlmProviderException.class)
    public ProblemDetail handleProvider(LlmProviderException ex) {
        return problem(
                HttpStatus.BAD_GATEWAY,
                "Falha no provedor de LLM",
                "Não foi possível obter resposta do provedor de LLM.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Erro inesperado", ex);
        return problem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno",
                "Ocorreu um erro inesperado.");
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        if (requestId != null) {
            problem.setProperty("requestId", requestId);
        }
        return problem;
    }
}