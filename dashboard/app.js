const SERVICES = ["player", "leaderboard", "session"];

function base64UrlEncode(bytes) {
    let bin = "";
    bytes.forEach((b) => (bin += String.fromCharCode(b)));
    return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function signDevJwt(roles) {
    const secret = document.getElementById("dev-secret").value;
    const sub = document.getElementById("dev-sub").value.trim();
    const header = base64UrlEncode(new TextEncoder().encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
    const now = Math.floor(Date.now() / 1000);
    const payload = base64UrlEncode(
        new TextEncoder().encode(JSON.stringify({ sub, roles, iat: now, exp: now + 3600 }))
    );
    const data = `${header}.${payload}`;
    const key = await crypto.subtle.importKey(
        "raw",
        new TextEncoder().encode(secret),
        { name: "HMAC", hash: "SHA-256" },
        false,
        ["sign"]
    );
    const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(data)));
    const token = `${data}.${base64UrlEncode(sig)}`;
    document.getElementById("jwt-input").value = token;
    logConsole(`Signed dev JWT (${roles.join(", ")}) for sub=${sub}`);
}

function logConsole(message, payload = null) {
    const el = document.getElementById("api-console");
    const body = payload ? `\n${JSON.stringify(payload, null, 2)}` : "";
    el.textContent = `[${new Date().toISOString()}] ${message}${body}`;
}

async function checkService(name) {
    const card = document.querySelector(`.service-card[data-service="${name}"]`);
    const badge = card.querySelector(".status-badge");
    const versionEl = card.querySelector('[data-field="version"]');
    const readyEl = card.querySelector('[data-field="readiness"]');
    const latencyEl = card.querySelector('[data-field="latency"]');
    const start = performance.now();

    try {
        const [healthRes, infoRes] = await Promise.all([
            fetch(`/svc/${name}/actuator/health`),
            fetch(`/svc/${name}/actuator/info`)
        ]);
        const elapsed = Math.round(performance.now() - start);
        const health = await healthRes.json();
        const info = infoRes.ok ? await infoRes.json() : {};

        const up = healthRes.ok && health.status === "UP";
        badge.textContent = up ? "UP" : "DEGRADED";
        badge.className = `status-badge ${up ? "status-up" : "status-down"}`;
        versionEl.textContent = info?.app?.version || "1.0.0";
        readyEl.textContent = health.status || "UNKNOWN";
        latencyEl.textContent = `${elapsed} ms`;
    } catch (err) {
        badge.textContent = "DOWN";
        badge.className = "status-badge status-down";
        versionEl.textContent = "—";
        readyEl.textContent = "UNREACHABLE";
        latencyEl.textContent = "—";
    }
}

async function refreshAll() {
    await Promise.all(SERVICES.map(checkService));
    document.getElementById("last-refresh").textContent = `Last sync: ${new Date().toLocaleTimeString()}`;
}

async function apiFetch(path, options = {}) {
    const token = document.getElementById("jwt-input").value.trim();
    const requestId = `dash-${crypto.randomUUID().slice(0, 8)}`;
    const headers = {
        "Content-Type": "application/json",
        "X-Request-Id": requestId,
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.headers || {})
    };
    const res = await fetch(path, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    return { status: res.status, requestId: res.headers.get("X-Request-Id") || requestId, data };
}

async function loadLeaderboard() {
    const game = encodeURIComponent(document.getElementById("lb-game").value.trim() || "apex-arena");
    const season = encodeURIComponent(document.getElementById("lb-season").value || "1");
    const res = await apiFetch(`/api/v1/leaderboards/${game}?season=${season}&limit=10`);
    const tbody = document.getElementById("lb-rows");
    if (res.status !== 200) {
        tbody.innerHTML = `<tr><td colspan="4" class="empty">Error ${res.status}: ${res.data?.message || "Failed"}</td></tr>`;
        logConsole(`GET leaderboard -> ${res.status} (requestId=${res.requestId})`, res.data);
        return;
    }
    const entries = res.data.entries || [];
    if (entries.length === 0) {
        tbody.innerHTML = '<tr><td colspan="4" class="empty">No scores recorded for this game/season yet.</td></tr>';
        return;
    }
    tbody.innerHTML = entries
        .map(
            (e) => `<tr>
                <td>#${e.rank}</td>
                <td><code>${e.playerId}</code></td>
                <td>${e.score}</td>
                <td>${new Date(e.achievedAt).toLocaleString()}</td>
            </tr>`
        )
        .join("");
}

document.getElementById("refresh-all").addEventListener("click", refreshAll);
document.getElementById("gen-player-jwt").addEventListener("click", () => signDevJwt(["PLAYER"]));
document.getElementById("gen-admin-jwt").addEventListener("click", () => signDevJwt(["ADMIN", "PLAYER"]));
document.getElementById("load-lb").addEventListener("click", loadLeaderboard);

document.getElementById("create-player-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const username = document.getElementById("player-username").value.trim();
    const res = await apiFetch("/api/v1/players", {
        method: "POST",
        body: JSON.stringify({ username })
    });
    logConsole(`POST /api/v1/players -> ${res.status} (requestId=${res.requestId})`, res.data);
});

document.getElementById("submit-score-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const eventId = document.getElementById("score-event-id").value.trim() || `evt-${crypto.randomUUID().slice(0, 8)}`;
    const gameId = document.getElementById("lb-game").value.trim() || "apex-arena";
    const season = Number(document.getElementById("lb-season").value || 1);
    const score = Number(document.getElementById("score-value").value);
    const res = await apiFetch("/api/v1/scores", {
        method: "POST",
        body: JSON.stringify({ eventId, gameId, season, score })
    });
    logConsole(`POST /api/v1/scores -> ${res.status} (requestId=${res.requestId})`, res.data);
    if (res.status === 200 || res.status === 201) {
        loadLeaderboard();
    }
});

document.getElementById("session-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const capacity = Number(document.getElementById("session-capacity").value);
    const res = await apiFetch("/api/v1/sessions", {
        method: "POST",
        body: JSON.stringify({ capacity })
    });
    if (res.data?.id) {
        document.getElementById("session-id-input").value = res.data.id;
    }
    logConsole(`POST /api/v1/sessions -> ${res.status} (requestId=${res.requestId})`, res.data);
});

document.getElementById("join-session-btn").addEventListener("click", async () => {
    const id = document.getElementById("session-id-input").value.trim();
    if (!id) return logConsole("Enter a Session UUID first");
    const res = await apiFetch(`/api/v1/sessions/${id}/join`, { method: "POST" });
    logConsole(`POST /api/v1/sessions/${id}/join -> ${res.status}`, res.data);
});

document.getElementById("close-session-btn").addEventListener("click", async () => {
    const id = document.getElementById("session-id-input").value.trim();
    if (!id) return logConsole("Enter a Session UUID first");
    const res = await apiFetch(`/api/v1/sessions/${id}/close`, { method: "POST" });
    logConsole(`POST /api/v1/sessions/${id}/close -> ${res.status}`, res.data);
});

refreshAll();
setInterval(refreshAll, 15000);
