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

## Roadmap

- [x] Fase 0: scaffold e endpoint de chat
- [ ] Fase 1: arquitetura em camadas e tratamento de erros
- [ ] Fase 2: cache e limite de taxa
- [ ] Fase 3: métricas e observabilidade
- [ ] Fase 4: fallback entre modelos
- [ ] Fase 5: testes de integração e CI

## Desenvolvido por

João Victor · [GitHub](https://github.com/nevvesdev) · [LinkedIn](https://www.linkedin.com/in/nevvesdev/)

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).