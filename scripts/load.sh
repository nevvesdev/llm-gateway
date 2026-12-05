#!/usr/bin/env bash
set -euo pipefail

URL="${GATEWAY_URL:-http://localhost:8080/api/v1/chat}"
ROUNDS="${ROUNDS:-3}"

PROMPTS=(
  "Explique o que é RAG em uma frase"
  "O que é o padrão circuit breaker?"
  "Explique idempotência em APIs REST em uma frase"
  "O que é consistência eventual?"
)

for round in $(seq 1 "$ROUNDS"); do
  for prompt in "${PROMPTS[@]}"; do
    status=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$URL" \
      -H "Content-Type: application/json" \
      -d "{\"message\":\"$prompt\"}")
    echo "rodada=$round status=$status prompt=$prompt"
    sleep 2
  done
done