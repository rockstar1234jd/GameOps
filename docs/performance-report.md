# Performance & Cache Benchmark Report

> **Important**: No fabricated benchmark numbers are included here. Populate the "Measured Results" tables after executing `tests/load/score-and-leaderboard.js` against a live Docker Compose or Kubernetes cluster.

## Test Target & Workload (Spec Section 5)
- **Script**: `tests/load/score-and-leaderboard.js` (`k6`)
- **Workload mix**: 70% `GET /api/v1/leaderboards/apex-arena?season=1&limit=20&page=0`, 30% `POST /api/v1/scores`
- **Profile**: 30s ramp to 50 VUs -> 4m at 100 concurrent VUs -> 30s ramp-down (5m total)
- **Targets**:
  - Leaderboard read `p95 < 300 ms`
  - Unexpected error rate `< 1%`

## Environment Metadata (Fill on Run)
- **CPU / RAM / OS**:
- **Runtime**: Docker Compose / kind / Minikube (specify replicas and resource limits)
- **Warmup**:
- **Redis Cache**: Disabled (baseline) vs. Enabled (`REDIS_ENABLED=true`, TTL=30s)

## Measured Results (Fill on Run)
| Run | Configuration | Throughput (RPS) | Leaderboard Read p95 (ms) | Score Write p95 (ms) | Error Rate (%) |
|---|---|---|---|---|---|
| Baseline | PostgreSQL only (`REDIS_ENABLED=false`) | _pending run_ | _pending run_ | _pending run_ | _pending run_ |
| Cached | PostgreSQL + Redis (`REDIS_ENABLED=true`) | _pending run_ | _pending run_ | _pending run_ | _pending run_ |

## Consistency & Invalidation Notes (FR13)
- Cache keys are versioned per `(gameId, season)` via `lb:ver:{gameId}:{season}`.
- When a player's personal best improves inside `LeaderboardService`, `evictGameSeason` increments the version key in `O(1)`, preventing stale top-N reads without `KEYS` scans.
- On Redis failure, `RedisLeaderboardCache` logs a warning and falls back directly to PostgreSQL.
