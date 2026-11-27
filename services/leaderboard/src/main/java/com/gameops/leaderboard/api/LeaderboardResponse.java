package com.gameops.leaderboard.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LeaderboardResponse(
        String gameId,
        int season,
        int page,
        int limit,
        long totalEntries,
        int totalPages,
        List<LeaderboardEntry> entries
) {
    public record LeaderboardEntry(
            long rank,
            UUID playerId,
            long score,
            Instant achievedAt
    ) {
    }
}
