# ADR 0005: JWT Authorization and Secrets Management

- **Status**: Accepted
- **Date**: 2026-11-27

## Context
Player identity must be derived from validated tokens rather than trusted request-body fields, administrative operations must be restricted, and no production credentials may be committed to git.

## Decision
1. All `/api/v1/**` endpoints act as OAuth2 Resource Servers validating Bearer JWTs (`NimbusJwtDecoder`, supporting either `GAMEOPS_JWK_SET_URI` for external OIDC/JWKS or `GAMEOPS_JWT_SECRET` for HS256).
2. `AuthenticatedPlayer` derives `playerId` from JWT `sub` (UUID) and rejects cross-player impersonation with `403 Forbidden` unless the caller holds `ROLE_ADMIN`.
3. `/api/v1/admin/**` requires `ROLE_ADMIN`. Only `/actuator/health/**`, `/actuator/info`, `/actuator/prometheus`, and OpenAPI docs are public.
4. No real secrets are committed: `.env.example` and `infra/k8s/base/secret.example.yaml` provide templates only; CI/CD injects ephemeral or secret-backed Kubernetes `Secret`s at deploy time.
