# Deployment & Rollback Runbook

## 1. Automated CI/CD vs. Local Manual Rollout
- **Automated PR CI (`.github/workflows/ci.yml`)**: Compiles all Maven modules, runs unit/API tests with JaCoCo coverage, executes PostgreSQL Testcontainers integration tests, builds Docker images, scans with Trivy, and deploys to an ephemeral `kind` cluster to run `scripts/smoke-test-k8s.sh`.
- **Automated CD (`.github/workflows/cd.yml`)**: On merge to `main`, builds and pushes immutable `sha-<12chars>` images to GHCR and deploys them to an ephemeral `kind` staging cluster (or a persistent staging cluster when `STAGING_KUBECONFIG` is configured).
- **Local Manual Rollout**: Developers use `docker compose` or `minikube`/`kind` with `kubectl apply -k infra/k8s/base` for local testing only; local deployment is not a substitute for CI/CD.

## 2. Local Kubernetes Deployment (Minikube / Kind)
```bash
# 1. Create namespace and runtime secret (never committed)
kubectl apply -f infra/k8s/base/namespace.yaml
kubectl -n gameops-staging create secret generic gameops-secrets \
  --from-literal=GAMEOPS_JWT_SECRET="dev-only-change-me-gameops-jwt-secret-key-2026" \
  --from-literal=POSTGRES_PASSWORD="dev-only-postgres-pass" \
  --from-literal=PLAYER_DB_PASSWORD="dev-only-player-pass" \
  --from-literal=LEADERBOARD_DB_PASSWORD="dev-only-leaderboard-pass" \
  --from-literal=SESSION_DB_PASSWORD="dev-only-session-pass"

# 2. Apply workloads, services, ingress, and HPA
kubectl apply -k infra/k8s/base
kubectl -n gameops-staging rollout status statefulset/postgres --timeout=120s
kubectl -n gameops-staging rollout status deployment/player-service --timeout=120s
kubectl -n gameops-staging rollout status deployment/leaderboard-service --timeout=120s
kubectl -n gameops-staging rollout status deployment/session-service --timeout=120s
```

## 3. Rollback Procedure
Kubernetes Deployments do not roll back automatically when a new ReplicaSet fails readiness probes. Each service sets `progressDeadlineSeconds: 60` and `revisionHistoryLimit: 5`.

```bash
# Inspect rollout status and revision history
kubectl -n gameops-staging rollout status deployment/leaderboard-service --timeout=70s
kubectl -n gameops-staging rollout history deployment/leaderboard-service

# Roll back immediately to the previous healthy revision
kubectl -n gameops-staging rollout undo deployment/leaderboard-service
kubectl -n gameops-staging rollout status deployment/leaderboard-service --timeout=120s
```
