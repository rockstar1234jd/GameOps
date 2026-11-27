package com.gameops.leaderboard.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gameops.leaderboard.api.LeaderboardResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Versioned Redis read-through cache for leaderboard pages.
 * Eviction bumps a lightweight per-(gameId, season) version key so stale pages expire naturally.
 */
@Component
@ConditionalOnProperty(name = "gameops.cache.enabled", havingValue = "true")
public class RedisLeaderboardCache implements LeaderboardCache {

    private static final Logger log = LoggerFactory.getLogger(RedisLeaderboardCache.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration ttl;

    public RedisLeaderboardCache(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${gameops.cache.ttl-seconds:30}") long ttlSeconds
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    @Override
    public Optional<LeaderboardResponse> get(String gameId, int season, int page, int limit) {
        try {
            String key = buildDataKey(gameId, season, page, limit);
            String json = redisTemplate.opsForValue().get(key);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, LeaderboardResponse.class));
        } catch (Exception ex) {
            log.warn("Redis cache read failed for {} season {}: {}", gameId, season, ex.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void put(String gameId, int season, int page, int limit, LeaderboardResponse response) {
        try {
            String key = buildDataKey(gameId, season, page, limit);
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(response), ttl);
        } catch (Exception ex) {
            log.warn("Redis cache write failed for {} season {}: {}", gameId, season, ex.getMessage());
        }
    }

    @Override
    public void evictGameSeason(String gameId, int season) {
        try {
            redisTemplate.opsForValue().increment(versionKey(gameId, season));
        } catch (Exception ex) {
            log.warn("Redis cache invalidation failed for {} season {}: {}", gameId, season, ex.getMessage());
        }
    }

    private String buildDataKey(String gameId, int season, int page, int limit) {
        String ver = redisTemplate.opsForValue().get(versionKey(gameId, season));
        String version = ver != null ? ver : "0";
        return "lb:v" + version + ":" + gameId + ":" + season + ":" + page + ":" + limit;
    }

    private static String versionKey(String gameId, int season) {
        return "lb:ver:" + gameId + ":" + season;
    }
}
