# Sample API Requests (`curl`)

Generate a local development JWT:
```bash
export TOKEN=$(bash scripts/generate-dev-jwt.sh "11111111-1111-4111-8111-111111111111" "PLAYER,ADMIN")
```

## 1. Player Service (`:8081` or via gateway `:8080`)
```bash
# Create player (201)
curl -i -X POST http://localhost:8081/api/v1/players \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Request-Id: demo-player-1" \
  -H "Content-Type: application/json" \
  -d '{"username":"viper_01"}'

# Read player (200)
curl -i -H "Authorization: Bearer $TOKEN" \
  http://localhost:8081/api/v1/players/11111111-1111-4111-8111-111111111111
```

## 2. Leaderboard Service (`:8082` or via gateway `:8080`)
```bash
# Submit score event (201)
curl -i -X POST http://localhost:8082/api/v1/scores \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"eventId":"match-1001","gameId":"apex-arena","season":1,"score":2450}'

# Idempotent replay (200, duplicate=true)
curl -i -X POST http://localhost:8082/api/v1/scores \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"eventId":"match-1001","gameId":"apex-arena","season":1,"score":2450}'

# Ranked leaderboard (200)
curl -i -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8082/api/v1/leaderboards/apex-arena?season=1&limit=10&page=0"
```

## 3. Session Service (`:8083` or via gateway `:8080`)
```bash
# Create session (201)
SESSION_ID=$(curl -sf -X POST http://localhost:8083/api/v1/sessions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"capacity":4}' | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")

# Join session (200)
curl -i -X POST "http://localhost:8083/api/v1/sessions/${SESSION_ID}/join" \
  -H "Authorization: Bearer $TOKEN"

# Close session (200)
curl -i -X POST "http://localhost:8083/api/v1/sessions/${SESSION_ID}/close" \
  -H "Authorization: Bearer $TOKEN"
```

## 4. OpenAPI / Swagger UI
- Player Service: `http://localhost:8081/swagger-ui.html`
- Leaderboard Service: `http://localhost:8082/swagger-ui.html`
- Session Service: `http://localhost:8083/swagger-ui.html`
