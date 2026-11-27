# ADR 0001: Microservice Boundaries

- **Status**: Accepted
- **Date**: 2026-11-27

## Context
GameOps models core online gaming backend capabilities: player identity profiles, high-throughput score ingestion & ranked leaderboards, and concurrency-critical multiplayer game sessions.

## Decision
Split the backend into three independent Spring Boot microservices:
1. `player-service` (port 8081): Player registration, username uniqueness, and profile reads.
2. `leaderboard-service` (port 8082): Idempotent score ingestion, personal-best tracking, and ranked seasonal leaderboards with optional Redis read-through caching.
3. `session-service` (port 8083): Session creation, capacity-enforced concurrent joins, and owner/admin-restricted session closure.

Shared cross-cutting contracts (uniform `ApiError`, `X-Request-Id` MDC correlation filter, JWT resource-server auto-configuration, OpenAPI schema config, and structured Logback logging) live in `services/common` as a compile-time library rather than a runtime service.

## Consequences
- Independent scaling: `leaderboard-service` can scale horizontally via HPA independently of `player-service` and `session-service`.
- Bounded failure domains: slow or restarted leaderboard pods do not block session joins or player lookups.
- No distributed transactions or synchronous cross-service RPC chains on hot write paths.
