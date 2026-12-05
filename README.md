# LLM Gateway

Gateway de LLM em Java com Spring Boot e Spring AI. Centraliza o acesso a modelos de linguagem com foco em observabilidade, cache, controle de limite e fallback.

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

## Testes automatizados

```bash
./mvnw clean verify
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

## Roadmap

- [x] Fase 0: scaffold e endpoint de chat
- [x] Fase 1: tratamento de erros, provedor isolado e modelo configurável
- [x] Fase 2: cache de respostas e limite de requisições
- [ ] Fase 3: métricas e observabilidade
- [ ] Fase 4: fallback entre modelos
- [ ] Fase 5: testes de integração e CI
## Desenvolvido por

João Victor · [GitHub](https://github.com/nevvesdev) · [LinkedIn](https://www.linkedin.com/in/nevvesdev/)

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).