# ADR 0002: Database-Per-Service Ownership

- **Status**: Accepted
- **Date**: 2026-11-27

## Context
Microservices that share tables couple schema migrations, lock contention, and blast radius across teams.

## Decision
Each service owns an isolated PostgreSQL database and dedicated least-privilege database role (`player_db`/`player_svc`, `leaderboard_db`/`leaderboard_svc`, `session_db`/`session_svc`), managed independently by Flyway migrations (`V1__*.sql`). Cross-service database joins are prohibited.

## Consequences
- Schema changes in one service cannot break another service's queries or Flyway history.
- Trade-off: `leaderboard-service` stores `playerId` UUIDs rather than joining `players.username`; clients enrich usernames via `player-service` if needed.
- Local Docker Compose and staging Kubernetes run a single PostgreSQL instance hosting the three logical databases for resource efficiency; production deployments can split onto separate instances with only connection-string changes.
