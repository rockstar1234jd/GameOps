package com.gameops.leaderboard.cache;

import com.gameops.leaderboard.api.LeaderboardResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@ConditionalOnProperty(name = "gameops.cache.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpLeaderboardCache implements LeaderboardCache {

    @Override
    public Optional<LeaderboardResponse> get(String gameId, int season, int page, int limit) {
        return Optional.empty();
    }

    @Override
    public void put(String gameId, int season, int page, int limit, LeaderboardResponse response) {
        // Cache disabled
    }

    @Override
    public void evictGameSeason(String gameId, int season) {
        // Cache disabled
    }
}
