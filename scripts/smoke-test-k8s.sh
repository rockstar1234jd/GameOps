#!/usr/bin/env bash
set -euo pipefail

NAMESPACE="${NAMESPACE:-gameops-staging}"

echo "Starting port-forwards for smoke test..."
kubectl -n "$NAMESPACE" port-forward svc/player-service 18081:8081 >/tmp/pf-player.log 2>&1 &
PF1=$!
kubectl -n "$NAMESPACE" port-forward svc/leaderboard-service 18082:8082 >/tmp/pf-lb.log 2>&1 &
PF2=$!
kubectl -n "$NAMESPACE" port-forward svc/session-service 18083:8083 >/tmp/pf-session.log 2>&1 &
PF3=$!

trap 'kill $PF1 $PF2 $PF3 2>/dev/null || true' EXIT
sleep 3

for port in 18081 18082 18083; do
  curl -sf "http://localhost:${port}/actuator/health/readiness" | grep -q '"UP"'
  echo "Service on port ${port} readiness=UP"
done

SECRET=$(kubectl -n "$NAMESPACE" get secret gameops-secrets -o jsonpath='{.data.GAMEOPS_JWT_SECRET}' | base64 -d)
TOKEN=$(GAMEOPS_JWT_SECRET="$SECRET" bash scripts/generate-dev-jwt.sh "11111111-1111-4111-8111-111111111111" "PLAYER,ADMIN")

curl -sf -X POST http://localhost:18081/api/v1/players \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{"username":"smoke_player"}' >/dev/null

curl -sf -X POST http://localhost:18082/api/v1/scores \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{"eventId":"smoke-evt-1","gameId":"apex","season":1,"score":1500}' >/dev/null

curl -sf -H "Authorization: Bearer ${TOKEN}" \
  "http://localhost:18082/api/v1/leaderboards/apex?season=1&limit=10" | grep -q '"score":1500'

SESSION_JSON=$(curl -sf -X POST http://localhost:18083/api/v1/sessions \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{"capacity":2}')
SESSION_ID=$(echo "$SESSION_JSON" | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")

curl -sf -X POST "http://localhost:18083/api/v1/sessions/${SESSION_ID}/join" \
  -H "Authorization: Bearer ${TOKEN}" >/dev/null
curl -sf -X POST "http://localhost:18083/api/v1/sessions/${SESSION_ID}/close" \
  -H "Authorization: Bearer ${TOKEN}" | grep -q '"CLOSED"'

echo "All Kubernetes smoke checks passed."
