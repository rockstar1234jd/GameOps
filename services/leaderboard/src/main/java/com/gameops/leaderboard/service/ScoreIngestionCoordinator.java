package com.gameops.leaderboard.service;

import com.gameops.leaderboard.api.ScoreSubmissionResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Coordinates idempotent score submission across concurrent duplicate-event races
 * without polluting the failed Hibernate transaction context.
 */
@Service
public class ScoreIngestionCoordinator {

    private final LeaderboardService leaderboardService;

    public ScoreIngestionCoordinator(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    public ScoreSubmissionResponse submitScore(
            String eventId,
            UUID playerId,
            String gameId,
            int season,
            long score
    ) {
        try {
            return leaderboardService.submitScoreInTransaction(eventId, playerId, gameId, season, score);
        } catch (DataIntegrityViolationException ex) {
            return leaderboardService.resolveConcurrentReplay(eventId, playerId, gameId, season, score);
        }
    }
}
