package com.gameops.leaderboard.api;

import java.time.Instant;
import java.util.UUID;

public record ScoreSubmissionResponse(
        String eventId,
        UUID playerId,
        String gameId,
        int season,
        long score,
        long personalBest,
        boolean duplicate,
        Instant recordedAt
) {
}
