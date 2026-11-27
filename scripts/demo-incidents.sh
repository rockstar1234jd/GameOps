#!/usr/bin/env bash
set -euo pipefail

# Demonstrates Incident 1 (pod kill recovery) and Incident 2 (bad revision detection & rollback)
NAMESPACE="${NAMESPACE:-gameops-staging}"

echo "=== Incident 1: Pod Deletion & Replacement Readiness ==="
POD=$(kubectl -n "$NAMESPACE" get pods -l app=leaderboard-service -o jsonpath='{.items[0].metadata.name}')
START_TS=$(date +%s)
kubectl -n "$NAMESPACE" delete pod "$POD"
kubectl -n "$NAMESPACE" rollout status deployment/leaderboard-service --timeout=60s
END_TS=$(date +%s)
echo "Replacement pod ready in $((END_TS - START_TS))s"

echo "=== Incident 2: Bad Revision Rollout & Rollback ==="
kubectl apply -k infra/k8s/overlays/bad-revision
if kubectl -n "$NAMESPACE" rollout status deployment/leaderboard-service --timeout=70s; then
  echo "ERROR: Expected bad revision rollout to fail"
  exit 1
fi
echo "Rollout failure detected as expected. Rolling back..."
kubectl -n "$NAMESPACE" rollout undo deployment/leaderboard-service
kubectl -n "$NAMESPACE" rollout status deployment/leaderboard-service --timeout=120s
echo "Rollback complete and healthy."
