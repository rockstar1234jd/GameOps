#!/usr/bin/env bash
set -euo pipefail

# Generates a local HS256 dev JWT using openssl + python3 (no external deps required).
SECRET="${GAMEOPS_JWT_SECRET:-dev-only-change-me-gameops-jwt-secret-key-2026}"
SUB="${1:-11111111-1111-4111-8111-111111111111}"
ROLES="${2:-PLAYER}"

python3 - "$SECRET" "$SUB" "$ROLES" <<'PY'
import base64, hashlib, hmac, json, sys, time

secret, sub, roles_csv = sys.argv[1], sys.argv[2], sys.argv[3]
roles = [r.strip() for r in roles_csv.split(",") if r.strip()]
b64 = lambda data: base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")

header = b64(json.dumps({"alg": "HS256", "typ": "JWT"}, separators=(",", ":")).encode())
now = int(time.time())
payload = b64(json.dumps({"sub": sub, "roles": roles, "iat": now, "exp": now + 3600}, separators=(",", ":")).encode())
signing_input = f"{header}.{payload}".encode("ascii")
sig = b64(hmac.new(secret.encode("utf-8"), signing_input, hashlib.sha256).digest())
print(f"{header}.{payload}.{sig}")
PY
