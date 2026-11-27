# GameOps — Cloud-Native Gaming Backend & DevOps Platform

[![CI](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)](.github/workflows/ci.yml)
[![CD](https://img.shields.io/badge/CD-GHCR%20%2B%20Kind%2FK8s-0EA5E9?logo=kubernetes&logoColor=white)](.github/workflows/cd.yml)
[![Java](https://img.shields.io/badge/Java-17%20LTS-orange?logo=openjdk&logoColor=white)](pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-6DB33F?logo=springboot&logoColor=white)](pom.xml)

A reproducible gaming backend built with three Spring Boot microservices, PostgreSQL database-per-service ownership, idempotent score ingestion, concurrency-safe session management, Prometheus/Grafana observability, an Operations Control Plane UI, Kubernetes deployment/rollback manifests, and automated GitHub Actions CI/CD.

---

## Architecture

```mermaid
flowchart LR
    Client["Client / k6 / Operations UI"] --> Gateway["Ingress / NGINX Gateway (:8080)"]
    Gateway --> Player["Player Service (:8081)"]
    Gateway --> Leaderboard["Leaderboard Service (:8082)"]
    Gateway --> Session["Session Service (:8083)"]

    Player --> PG1[("PostgreSQL: player_db")]
    Leaderboard --> PG2[("PostgreSQL: leaderboard_db")]
    Leaderboard -. optional FR13 .-> Redis[("Redis Cache")]
    Session --> PG3[("PostgreSQL: session_db")]

    Player & Leaderboard & Session --> Prom["Prometheus (:9090)"] --> Graf["Grafana (:3000)"]
```

## Quick Start

### 1. Local Build & Test (Maven + H2 PostgreSQL Mode)
```bash
mvn clean verify -B
```

### 2. Full Local Stack (Docker Compose)
```bash
cp .env.example .env
docker compose up --build -d
```
- **Operations Dashboard**: http://localhost:8080 (sign dev JWTs, check health/versions, run live API calls)
- **Grafana**: http://localhost:3000 (`admin` / `admin`) — provisioned with `GameOps Services Overview`
- **Prometheus**: http://localhost:9090
- **OpenAPI / Swagger UI**: `/swagger-ui.html` on ports `8081`, `8082`, `8083`

Optional Redis read-through cache mode ([ADR 0003](docs/adr/0003-score-idempotency-and-ranking.md)):
```bash
REDIS_ENABLED=true docker compose --profile redis up --build -d
```

### 3. Local Kubernetes (Minikube / Kind)
See [Deployment & Rollback Runbook](docs/runbooks/deployment-and-rollback.md) and [Incident Drills](docs/runbooks/incident-demos.md).

---

## API Summary (`/api/v1`)

All `/api/v1/**` endpoints validate Bearer JWTs (`401` when missing/invalid), propagate `X-Request-Id` into logs and JSON error payloads (`{code, message, requestId, timestamp, path}`), and derive player identity from JWT `sub`. Administrative endpoints (`/api/v1/admin/**`) require `ROLE_ADMIN` (`403` otherwise).

| Service | Method & Path | Purpose | Status Codes |
|---|---|---|---|
| Player (`8081`) | `POST /api/v1/players` | Register player profile | `201`, `400`, `401`, `403`, `409` |
| Player (`8081`) | `GET /api/v1/players/{id}` | Read player profile | `200`, `401`, `404` |
| Leaderboard (`8082`) | `POST /api/v1/scores` | Idempotent score ingestion | `201`, `200` (replay), `400`, `401`, `403`, `409` |
| Leaderboard (`8082`) | `GET /api/v1/leaderboards/{gameId}` | Ranked seasonal top-N (`limit` 1–100, `page`) | `200`, `400`, `401` |
| Session (`8083`) | `POST /api/v1/sessions` | Create game session (`capacity` 1–100) | `201`, `400`, `401` |
| Session (`8083`) | `POST /api/v1/sessions/{id}/join` | Concurrency-safe session join (`SELECT FOR UPDATE`) | `200`, `401`, `403`, `404`, `409` |
| Session (`8083`) | `POST /api/v1/sessions/{id}/close` | Close session (owner or `ADMIN`) | `200`, `401`, `403`, `404`, `409` |
| All | `GET /actuator/health` | Liveness/readiness probes (sensitive actuators disabled) | `200`, `503` |

Sample `curl` commands: [docs/api/sample-requests.md](docs/api/sample-requests.md).

---

## Verified Local Build & Coverage Results

Executed with `mvn verify -B` on Windows 11 (Java `17.0.12`, H2 in PostgreSQL compatibility mode with Flyway migrations):

| Module | Tests Run | Failures / Errors | Line Coverage (JaCoCo) |
|---|---|---|---|
| `services/common` | 7 | 0 | 61 / 203 lines (security auto-config exercised via service integration suites) |
| `services/player` | 2 | 0 | **87.7%** (57 / 65 lines; `PlayerService` 81.0%) |
| `services/leaderboard` | 3 | 0 | **77.2%** (176 / 228 lines; **92.5%** in `LeaderboardService`, **100%** in `ScoreIngestionCoordinator`) |
| `services/session` | 2 | 0 | **88.4%** (130 / 147 lines; `SessionService` 89.6%) |

> **Environment note**: Docker, `kubectl`, `kind`, and `k6` are not installed on the local build host where the Maven suite was verified. Container builds, PostgreSQL Testcontainers (`*PostgresIT` via `-Ppostgres-it`), Trivy scans, ephemeral `kind` cluster smoke tests, and k6 benchmarks are defined in [`.github/workflows/`](.github/workflows) and [`tests/load/`](tests/load) and should be recorded in [docs/performance-report.md](docs/performance-report.md) when executed on a container-enabled host.

---

## Repository Layout

- [`services/common`](services/common) — Shared `ApiError`, `GlobalExceptionHandler` (bounded `503` on DB failures), `RequestCorrelationFilter`, JWT resource-server auto-config, OpenAPI, Logstash JSON logging
- [`services/player`](services/player) — Player profile microservice, Flyway `V1`, unit/API/Testcontainers tests, Dockerfile
- [`services/leaderboard`](services/leaderboard) — Score ingestion & ranking microservice, deterministic tie-breaking, optional Redis cache, concurrency tests, Dockerfile
- [`services/session`](services/session) — Session lifecycle microservice, pessimistic row locking + `@Version`, concurrency tests, Dockerfile
- [`dashboard`](dashboard) — Operations Control Plane UI + NGINX API gateway proxy
- [`infra/k8s`](infra/k8s) — Kustomize manifests (`Namespace`, `ConfigMap`, `Secret` template, PostgreSQL `StatefulSet`, 2-replica `Deployment`s with probes & limits, `Ingress`, `HPA`, `bad-revision` drill overlay)
- [`monitoring`](monitoring) — Prometheus scrape & SLO alert rules, Grafana datasource & dashboard provisioning
- [`tests/load`](tests/load) — `k6` 100-VU mixed read/write load test & guide
- [`docs`](docs) — Architecture Decision Records (`adr/0001`–`0005`), deployment/rollback & incident runbooks, postmortem template, sample API requests
- [`scripts`](scripts) — Dev JWT generator, Kubernetes smoke test, and incident drill automation

---

## Architecture Decision Records & Runbooks
- [ADR 0001: Microservice Boundaries](docs/adr/0001-service-boundaries.md)
- [ADR 0002: Database-Per-Service Ownership](docs/adr/0002-database-per-service.md)
- [ADR 0003: Score Idempotency, Ranking & Cache](docs/adr/0003-score-idempotency-and-ranking.md)
- [ADR 0004: Session Concurrency Control](docs/adr/0004-session-concurrency-control.md)
- [ADR 0005: JWT Authorization & Secrets](docs/adr/0005-auth-and-secrets.md)
- [Deployment & Rollback Runbook](docs/runbooks/deployment-and-rollback.md)
- [Incident Drills Runbook](docs/runbooks/incident-demos.md)
- [Postmortem Template](docs/incidents/postmortem-template.md)

## Known Limitations
- Local Docker Compose and staging Kubernetes run a single PostgreSQL StatefulSet hosting three isolated logical databases; production requires managed multi-AZ PostgreSQL with automated backups.
- Development HS256 JWT signing is convenient for local testing; production deployments should configure `GAMEOPS_JWK_SET_URI` against an external OIDC/JWKS identity provider.
