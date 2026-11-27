# Incident Drills & Operational Recovery Runbook

## Incident 1 — Pod Deletion Recovery
**Goal**: Verify stateless service availability (2 replicas) and Kubernetes self-healing readiness (< 60s target after image is cached).
```bash
kubectl -n gameops-staging get pods -l app=leaderboard-service
POD=$(kubectl -n gameops-staging get pods -l app=leaderboard-service -o jsonpath='{.items[0].metadata.name}')
kubectl -n gameops-staging delete pod "$POD"
kubectl -n gameops-staging wait --for=condition=Ready pod -l app=leaderboard-service --timeout=60s
```
While the deleted pod terminates, the second replica continues serving `/api/v1/leaderboards/*` without downtime.

## Incident 2 — Bad Revision Rollout & Rollback
**Goal**: Detect a failing deployment (`progressDeadlineSeconds: 60`) and restore the last known-good revision within 2 minutes.
```bash
kubectl apply -k infra/k8s/overlays/bad-revision
kubectl -n gameops-staging rollout status deployment/leaderboard-service --timeout=70s || true
kubectl -n gameops-staging describe deployment leaderboard-service
kubectl -n gameops-staging rollout undo deployment/leaderboard-service
kubectl -n gameops-staging rollout status deployment/leaderboard-service --timeout=120s
```
Or run Incidents 1 & 2 end-to-end with `bash scripts/demo-incidents.sh`.

## Incident 3 — Database Outage & Bounded 503 Recovery
**Goal**: Prove services fail fast with HTTP `503 SERVICE_UNAVAILABLE` rather than hanging indefinitely when PostgreSQL is unavailable, and recover cleanly on DB restart.
- Bounded timeouts configured in `application.yml`:
  - `spring.datasource.hikari.connection-timeout: 2000` (2s)
  - `spring.datasource.hikari.validation-timeout: 1000` (1s)
  - `jakarta.persistence.query.timeout: 3000` (3s)
- `GlobalExceptionHandler` maps `DataAccessException` and `TransactionException` to HTTP `503` with `ApiError(code="SERVICE_UNAVAILABLE", requestId=...)`.
- `/actuator/health/readiness` automatically reports `DOWN` (503) while DB is unreachable so Kubernetes stops routing traffic to affected pods.

```bash
# Docker Compose drill:
docker compose stop postgres
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8082/api/v1/leaderboards/apex?season=1
# Expected: HTTP/1.1 503 within ~2s with {"code":"SERVICE_UNAVAILABLE","requestId":"..."}

docker compose start postgres
# Wait for readiness UP, then re-test -> HTTP/1.1 200
```
