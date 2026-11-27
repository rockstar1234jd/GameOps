package com.gameops.leaderboard.cache;

import com.gameops.leaderboard.api.LeaderboardResponse;

import java.util.Optional;

public interface LeaderboardCache {
    Optional<LeaderboardResponse> get(String gameId, int season, int page, int limit);

    void put(String gameId, int season, int page, int limit, LeaderboardResponse response);

    void evictGameSeason(String gameId, int season);
}
