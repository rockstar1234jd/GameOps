# GameOps Load Testing Guide

## Prerequisites
- Running stack via `docker compose up --build -d` or Kubernetes port-forward (`kubectl -n gameops-staging port-forward svc/leaderboard-service 8082:8082`)
- [k6](https://k6.io/) installed locally

## Run Baseline Benchmark (100 VUs, 5m)
```bash
k6 run \
  -e LEADERBOARD_URL=http://localhost:8082 \
  -e GAMEOPS_JWT_SECRET=dev-only-change-me-gameops-jwt-secret-key-2026 \
  tests/load/score-and-leaderboard.js
```

## Run Redis Cache Comparison (FR13)
```bash
REDIS_ENABLED=true docker compose --profile redis up -d --build leaderboard-service
k6 run tests/load/score-and-leaderboard.js
```

Record measured results (hardware, CPU/RAM, warmup, RPS, p95, error rate) in `docs/performance-report.md`.
