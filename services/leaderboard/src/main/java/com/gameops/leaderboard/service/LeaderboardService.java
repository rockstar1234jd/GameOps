package com.gameops.leaderboard.service;

import com.gameops.common.error.ConflictException;
import com.gameops.leaderboard.api.LeaderboardResponse;
import com.gameops.leaderboard.api.LeaderboardResponse.LeaderboardEntry;
import com.gameops.leaderboard.api.ScoreSubmissionResponse;
import com.gameops.leaderboard.cache.LeaderboardCache;
import com.gameops.leaderboard.domain.BestScoreEntity;
import com.gameops.leaderboard.domain.BestScoreId;
import com.gameops.leaderboard.domain.ScoreEventEntity;
import com.gameops.leaderboard.repository.BestScoreRepository;
import com.gameops.leaderboard.repository.ScoreEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LeaderboardService {

    private final ScoreEventRepository scoreEventRepository;
    private final BestScoreRepository bestScoreRepository;
    private final LeaderboardCache leaderboardCache;
    private final Counter acceptedCounter;
    private final Counter duplicateCounter;
    private final Counter cacheHitCounter;
    private final Counter cacheMissCounter;

    public LeaderboardService(
            ScoreEventRepository scoreEventRepository,
            BestScoreRepository bestScoreRepository,
            LeaderboardCache leaderboardCache,
            MeterRegistry meterRegistry
    ) {
        this.scoreEventRepository = scoreEventRepository;
        this.bestScoreRepository = bestScoreRepository;
        this.leaderboardCache = leaderboardCache;
        this.acceptedCounter = Counter.builder("gameops.scores.accepted").register(meterRegistry);
        this.duplicateCounter = Counter.builder("gameops.scores.duplicate").register(meterRegistry);
        this.cacheHitCounter = Counter.builder("gameops.leaderboard.cache").tag("result", "hit").register(meterRegistry);
        this.cacheMissCounter = Counter.builder("gameops.leaderboard.cache").tag("result", "miss").register(meterRegistry);
    }

    @Transactional
    public ScoreSubmissionResponse submitScoreInTransaction(
            String eventId,
            UUID playerId,
            String gameId,
            int season,
            long score
    ) {
        Optional<ScoreEventEntity> existingEvent = scoreEventRepository.findById(eventId);
        if (existingEvent.isPresent()) {
            return verifyExistingEvent(existingEvent.get(), playerId, gameId, season, score);
        }

        Instant now = Instant.now();
        ScoreEventEntity savedEvent = scoreEventRepository.saveAndFlush(
                new ScoreEventEntity(eventId, playerId, gameId, season, score, now)
        );

        BestScoreId bestId = new BestScoreId(playerId, gameId, season);
        BestScoreEntity best = bestScoreRepository.findByIdForUpdate(bestId).orElse(null);
        boolean bestUpdated = false;
        long personalBest;
        if (best == null) {
            best = bestScoreRepository.save(new BestScoreEntity(bestId, score, now));
            personalBest = best.getScore();
            bestUpdated = true;
        } else {
            bestUpdated = best.updateIfHigher(score, now);
            personalBest = best.getScore();
        }

        if (bestUpdated) {
            leaderboardCache.evictGameSeason(gameId, season);
        }
        acceptedCounter.increment();

        return new ScoreSubmissionResponse(
                savedEvent.getEventId(),
                playerId,
                gameId,
                season,
                score,
                personalBest,
                false,
                savedEvent.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public ScoreSubmissionResponse resolveConcurrentReplay(
            String eventId,
            UUID playerId,
            String gameId,
            int season,
            long score
    ) {
        ScoreEventEntity existing = scoreEventRepository.findById(eventId)
                .orElseThrow(() -> new ConflictException(
                        "SCORE_EVENT_CONFLICT",
                        "Concurrent conflict processing score event " + eventId
                ));
        return verifyExistingEvent(existing, playerId, gameId, season, score);
    }

    @Transactional(readOnly = true)
    public LeaderboardResponse getLeaderboard(String gameId, int season, int page, int limit) {
        Optional<LeaderboardResponse> cached = leaderboardCache.get(gameId, season, page, limit);
        if (cached.isPresent()) {
            cacheHitCounter.increment();
            return cached.get();
        }
        cacheMissCounter.increment();

        Page<BestScoreEntity> results = bestScoreRepository
                .findByIdGameIdAndIdSeasonOrderByScoreDescAchievedAtAscIdPlayerIdAsc(
                        gameId,
                        season,
                        PageRequest.of(page, limit)
                );

        long baseRank = (long) page * limit;
        List<BestScoreEntity> content = results.getContent();
        List<LeaderboardEntry> entries = new ArrayList<>(content.size());
        for (int i = 0; i < content.size(); i++) {
            BestScoreEntity row = content.get(i);
            entries.add(new LeaderboardEntry(
                    baseRank + i + 1,
                    row.getId().getPlayerId(),
                    row.getScore(),
                    row.getAchievedAt()
            ));
        }

        LeaderboardResponse response = new LeaderboardResponse(
                gameId,
                season,
                page,
                limit,
                results.getTotalElements(),
                results.getTotalPages(),
                entries
        );
        leaderboardCache.put(gameId, season, page, limit, response);
        return response;
    }

    @Transactional(readOnly = true)
    public long countScoreEvents() {
        return scoreEventRepository.count();
    }

    public void evictCache(String gameId, int season) {
        leaderboardCache.evictGameSeason(gameId, season);
    }

    private ScoreSubmissionResponse verifyExistingEvent(
            ScoreEventEntity existing,
            UUID playerId,
            String gameId,
            int season,
            long score
    ) {
        if (!existing.matchesPayload(playerId, gameId, season, score)) {
            throw new ConflictException(
                    "SCORE_EVENT_CONFLICT",
                    "Event ID already exists with a different payload"
            );
        }
        long personalBest = bestScoreRepository.findById(new BestScoreId(playerId, gameId, season))
                .map(BestScoreEntity::getScore)
                .orElse(existing.getScore());
        duplicateCounter.increment();
        return new ScoreSubmissionResponse(
                existing.getEventId(),
                existing.getPlayerId(),
                existing.getGameId(),
                existing.getSeason(),
                existing.getScore(),
                personalBest,
                true,
                existing.getCreatedAt()
        );
    }
}
