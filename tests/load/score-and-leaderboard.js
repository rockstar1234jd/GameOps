import http from "k6/http";
import { check, sleep } from "k6";
import encoding from "k6/encoding";
import crypto from "k6/crypto";
import { Rate, Trend } from "k6/metrics";

// Target from spec Section 5: 100 concurrent VUs for 5 minutes, p95 < 300ms for leaderboard reads, < 1% unexpected failures
export const options = {
    stages: [
        { duration: "30s", target: 50 },
        { duration: "4m", target: 100 },
        { duration: "30s", target: 0 }
    ],
    thresholds: {
        http_req_failed: ["rate<0.01"],
        "http_req_duration{endpoint:leaderboard_read}": ["p(95)<300"]
    }
};

const LEADERBOARD_URL = __ENV.LEADERBOARD_URL || "http://localhost:8082";
const JWT_SECRET = __ENV.GAMEOPS_JWT_SECRET || "dev-only-change-me-gameops-jwt-secret-key-2026";
const unexpectedFailures = new Rate("unexpected_failures");
const readLatency = new Trend("leaderboard_read_ms");

function b64Url(str) {
    return encoding.b64encode(str, "rawurl");
}

function makeJwt(sub) {
    const header = b64Url(JSON.stringify({ alg: "HS256", typ: "JWT" }));
    const now = Math.floor(Date.now() / 1000);
    const payload = b64Url(JSON.stringify({ sub, roles: ["PLAYER"], iat: now, exp: now + 7200 }));
    const sig = crypto.hmac("sha256", JWT_SECRET, `${header}.${payload}`, "base64rawurl");
    return `${header}.${payload}.${sig}`;
}

export function setup() {
    const tokens = [];
    for (let i = 0; i < 100; i++) {
        const hex = i.toString(16).padStart(12, "0");
        tokens.push(makeJwt(`00000000-0000-4000-8000-${hex}`));
    }
    return { tokens };
}

export default function (data) {
    const token = data.tokens[(__VU - 1) % data.tokens.length];
    const headers = {
        "Content-Type": "application/json",
        Authorization: `Bearer ${token}`
    };

    // 70% leaderboard reads, 30% score submissions (realistic read-heavy gaming workload)
    if (Math.random() < 0.7) {
        const res = http.get(`${LEADERBOARD_URL}/api/v1/leaderboards/apex-arena?season=1&limit=20&page=0`, {
            headers,
            tags: { endpoint: "leaderboard_read" }
        });
        readLatency.add(res.timings.duration);
        const ok = check(res, { "read status 200": (r) => r.status === 200 });
        unexpectedFailures.add(!ok);
    } else {
        const eventId = `k6-${__VU}-${__ITER}`;
        const score = Math.floor(Math.random() * 10000);
        const res = http.post(
            `${LEADERBOARD_URL}/api/v1/scores`,
            JSON.stringify({ eventId, gameId: "apex-arena", season: 1, score }),
            { headers, tags: { endpoint: "score_write" } }
        );
        const ok = check(res, { "write status 200 or 201": (r) => r.status === 200 || r.status === 201 });
        unexpectedFailures.add(!ok);
    }

    sleep(0.2);
}
