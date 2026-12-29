#!/usr/bin/env bash
# Demonstração para entrevista: transferir R$ 120,00 de uma conta com R$ 100,00.
# Antes, suba a API com os dados fictícios:  ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
set -euo pipefail
API=${API:-http://localhost:8080}

echo "1) Login da Ana (cliente fictícia)"
TOKEN=$(curl -s -X POST "$API/auth/login" -H 'Content-Type: application/json' \
  -d '{"email":"ana@exemplo.com","senha":"senha-demo-123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')

saldo() { curl -s "$API/contas/$1/saldo" -H "Authorization: Bearer $TOKEN"; echo; }

echo; echo "2) Saldo da Ana antes:"; saldo 10000001

echo; echo "3) Tentando transferir R\$ 120,00 para o Bruno (conta 20000002):"
curl -s -w '\n(HTTP %{http_code})\n' -X POST "$API/transferencias" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -H "Idempotency-Key: demo-$(date +%s)" \
  -d '{"contaOrigem":"10000001","contaDestino":"20000002","valor":120.00,"descricao":"Demonstração"}'

echo; echo "4) Saldo da Ana depois (continua igual):"; saldo 10000001
