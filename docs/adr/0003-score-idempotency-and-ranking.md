# ADR 0003: Score Idempotency, Deterministic Ranking, and Optional Cache

- **Status**: Accepted
- **Date**: 2026-11-27

## Context
Game clients and match servers frequently retry score submissions on network timeouts. Duplicate retries must not inflate scores, conflicting payloads must be rejected, and leaderboard ties must resolve deterministically.

## Decision
1. **Idempotent ingestion**: `POST /api/v1/scores` writes `score_events (event_id PK)` and updates `best_scores (player_id, game_id, season PK)` inside a single `@Transactional` boundary.
   - Identical replay (`playerId`, `gameId`, `season`, `score` match) returns `200 OK` with `duplicate: true`.
   - Conflicting payload for an existing `eventId` returns `409 Conflict` (`SCORE_EVENT_CONFLICT`).
   - Concurrent duplicate races catching `DataIntegrityViolationException` re-verify in a clean read transaction (`ScoreIngestionCoordinator`).
2. **Deterministic ranking**: Queries sort by `score DESC, achieved_at ASC, player_id ASC`, backed by composite index `idx_best_scores_ranking`. Personal bests only update when `candidateScore > currentBest`, preserving earlier `achieved_at` on ties.
3. **Optional Redis cache (FR13)**: Disabled by default (`REDIS_ENABLED=false`). When enabled, `RedisLeaderboardCache` caches paginated responses under versioned keys (`lb:v{ver}:{gameId}:{season}:{page}:{limit}`) and bumps `lb:ver:{gameId}:{season}` on personal-best improvements, degrading gracefully to PostgreSQL if Redis is unreachable.
