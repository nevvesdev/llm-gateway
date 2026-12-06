# LLM Gateway
[![CI](https://github.com/nevvesdev/llm-gateway/actions/workflows/ci.yml/badge.svg)](https://github.com/nevvesdev/llm-gateway/actions/workflows/ci.yml)

Gateway que fica entre uma aplicação e o Gemini: entrega respostas com cache, limita o uso por cliente, troca de modelo quando um falha e expõe tudo em métricas e em um dashboard do Grafana.
## Stack

- Java 21
- Spring Boot 4.2.0
- Spring AI 2.1 (Google GenAI / Gemini)
- Maven

## Como rodar

Pré-requisito: uma chave de API do Google AI Studio.

```bash
export GEMINI_API_KEY=sua_chave
./mvnw spring-boot:run
```

Variáveis de ambiente:

| Variável | Obrigatória | Padrão | Descrição |
|---|---|---|---|
| `GEMINI_API_KEY` | sim | - | Chave da API do Gemini |
| `GEMINI_MODEL` | não | `gemini-3.5-flash-lite` | Modelo usado nas chamadas |
| `GEMINI_FALLBACK_MODEL` | não | `gemini-3.5-flash` | Modelo de reserva, usado quando o modelo principal falha ou excede a cota |

## Respostas de erro

Todos os erros seguem o padrão RFC 9457 (`application/problem+json`). Detalhes internos do provedor ficam só nos logs.

| Situação | Status |
|---|---|
| Mensagem vazia ou inválida | 400 |
| Limite de uso do provedor excedido | 429 |
| Falha do provedor de LLM | 502 |
| Erro inesperado | 500 |

## Testar

```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"message":"Explique o que é RAG em uma frase"}'
```

Resposta esperada:

```json
{"answer":"..."}
```

## Arquitetura

```
api (controller, dto, tratamento de erros)
  -> service (regras do gateway)
    -> provider (interface LlmProvider, implementação Gemini)
```

## Cache de respostas

Prompts idênticos (ignorando espaços nas pontas) são respondidos por um cache em memória (Caffeine), sem nova chamada ao provedor. Configuração em `spring.cache.caffeine.spec` (padrão: 500 entradas, 10 minutos). Falhas do provedor não são armazenadas.

## Limite de requisições

Cada cliente (IP) tem um limite de requisições por janela, aplicado em `/api/**` com o algoritmo token bucket (Bucket4j). Ao exceder, a API responde `429` com o cabeçalho `Retry-After`.

| Propriedade | Padrão | Descrição |
|---|---|---|
| `gateway.rate-limit.capacity` | `10` | Requisições permitidas por janela |
| `gateway.rate-limit.period` | `1m` | Tamanho da janela |

## Observabilidade

O Actuator expõe as métricas em `/actuator/prometheus` (formato Prometheus) e `/actuator/metrics`.

| Métrica | Origem | O que mostra |
|---|---|---|
| `llm_gateway_requests_seconds_*` | gateway | Contagem e latência das requisições, com a tag `outcome` (`success`, `provider_rate_limited`, `provider_error`, `error`) |
| `llm_gateway_client_rate_limited_total` | gateway | Requisições recusadas pelo limite por cliente |
| `cache_gets_total` | Spring Cache | Acertos (`hit`) e erros (`miss`) do cache de respostas |
| `gen_ai_client_operation_seconds_*` | Spring AI | Tempo gasto nas chamadas ao modelo |
| `gen_ai_client_token_usage_total` | Spring AI | Tokens de entrada e saída (quando o provedor informa) |

Cada requisição recebe um `X-Request-Id` (o cliente pode enviar o seu). O valor aparece no cabeçalho da resposta, nos logs e no campo `requestId` das respostas de erro.

Segurança: em produção, os endpoints do Actuator devem ficar em uma porta de gerenciamento separada, fora do acesso público.

## Fallback entre modelos

Quando o modelo principal falha (erro do provedor, modelo indisponível ou cota esgotada), o gateway tenta o modelo de reserva antes de responder erro ao cliente.

```
ChatService → CachedLlmProvider → FallbackLlmProvider → GeminiProvider (principal)
                                                      → GeminiProvider (reserva)
```

- O cache fica por fora: respostas em cache não gastam chamada em nenhum modelo.
- Se os dois modelos falham, o cliente recebe o erro do último, no mesmo formato RFC 9457.
- Cada acionamento incrementa a métrica `llm.gateway.fallback` (tags `from` e `to`), exibida no dashboard.
- Modelos configuráveis por `GEMINI_MODEL` (principal) e `GEMINI_FALLBACK_MODEL` (reserva).

## Testes

```bash
./mvnw verify
```

- **Unitários:** provedor Gemini (tradução de erros e modelo por chamada), fallback, cache, limite por cliente, métricas, filtro de request id e serviço.
- **Integração:** o contexto Spring completo sobe e recebe requisições HTTP reais via MockMvc. Só o Gemini é simulado, então o filtro de request id, o limite por cliente, o cache, o fallback, a tradução de erros e as respostas RFC 9457 rodam de verdade.

O pipeline do GitHub Actions executa `./mvnw verify` a cada push e pull request.

## Dashboard de observabilidade

Stack local com Prometheus e Grafana, com o dashboard do gateway provisionado automaticamente.

```bash
docker-compose -f observability/docker-compose.yml up -d
```

| Serviço | URL | Acesso |
|---|---|---|
| Grafana | http://localhost:3000 | admin / admin (padrão local, altere com `GRAFANA_ADMIN_PASSWORD`) |
| Prometheus | http://localhost:9090 | sem autenticação |

O dashboard **LLM Gateway** fica na pasta de mesmo nome. Para gerar tráfego de exemplo, com o app rodando:

```bash
./scripts/load.sh
```

Para parar a stack: `docker-compose -f observability/docker-compose.yml down`.

![Dashboard do gateway](docs/img/grafana-dashboard.png)

## Decisões de arquitetura

| Decisão | Motivo |
|---|---|
| Decorator para cache e fallback sobre a interface `LlmProvider` | Cada responsabilidade em uma classe, composta em cadeia; trocar o provedor não toca o cache nem o fallback |
| Cache por fora do fallback | Resposta em cache não gasta chamada em nenhum modelo nem aciona fallback |
| Token bucket por IP (Bucket4j) | Protege a cota do provedor e dá a cada cliente uma fatia justa, com `Retry-After` no 429 |
| `ProblemDetail` (RFC 9457) com `requestId` | Erros padronizados e rastreáveis do cliente até o log |
| Métricas por resultado (`success`, `provider_rate_limited`, `provider_error`) | Distingue falha do provedor de recusa do próprio gateway |
| Contadores registrados na inicialização | Painéis mostram zero, e não "sem dados", antes do primeiro evento |
| Gemini simulado nos testes de integração | O resto da pilha roda de verdade, sem rede nem cota |

## Roadmap

- [x] Fase 0: scaffold e endpoint de chat
- [x] Fase 1: tratamento de erros, provedor isolado e modelo configurável
- [x] Fase 2: cache de respostas e limite de requisições
- [x] Fase 3: métricas e correlação de logs
- [x] Fase 3B: stack Prometheus e Grafana com dashboard provisionado
- [x] Fase 4: fallback entre modelos
- [x] Fase 5: testes de integração e CI

## Desenvolvido por

João Victor · [GitHub](https://github.com/nevvesdev) · [LinkedIn](https://www.linkedin.com/in/nevvesdev/)

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).