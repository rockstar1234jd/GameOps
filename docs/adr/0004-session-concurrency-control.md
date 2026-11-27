# ADR 0004: Session Concurrency Control

- **Status**: Accepted
- **Date**: 2026-11-27

## Context
Multiple players concurrently joining a nearly-full session can race past an application-level capacity check if reads are not serialized.

## Decision
`SessionService.joinSession` acquires a pessimistic row lock (`SELECT ... FOR UPDATE` via `@Lock(LockModeType.PESSIMISTIC_WRITE)`) on the `sessions` row before validating `status == OPEN`, membership uniqueness (`session_members(session_id, player_id)` PK), and `member_count < capacity`. The entity also maintains a `@Version` column for optimistic concurrency visibility.

## Consequences
- Zero oversubscription under concurrent joins (verified in `SessionConcurrencyTest`).
- Callers exceeding capacity receive deterministic `409 Conflict` (`SESSION_FULL`) instead of transient `OptimisticLockException` 500s.
- Lock duration is bounded to a single short primary-key transaction (`jakarta.persistence.query.timeout: 3000ms`).
