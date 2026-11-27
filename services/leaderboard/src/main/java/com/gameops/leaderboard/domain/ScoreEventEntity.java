package com.gameops.leaderboard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "score_events")
public class ScoreEventEntity implements Persistable<String> {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false, length = 128)
    private String eventId;

    @Column(name = "player_id", nullable = false, updatable = false)
    private UUID playerId;

    @Column(name = "game_id", nullable = false, updatable = false, length = 64)
    private String gameId;

    @Column(name = "season", nullable = false, updatable = false)
    private int season;

    @Column(name = "score", nullable = false, updatable = false)
    private long score;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean isNew = true;

    protected ScoreEventEntity() {
    }

    public ScoreEventEntity(String eventId, UUID playerId, String gameId, int season, long score, Instant createdAt) {
        this.eventId = eventId;
        this.playerId = playerId;
        this.gameId = gameId;
        this.season = season;
        this.score = score;
        this.createdAt = createdAt;
        this.isNew = true;
    }

    @Override
    public String getId() {
        return eventId;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    public String getEventId() {
        return eventId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getGameId() {
        return gameId;
    }

    public int getSeason() {
        return season;
    }

    public long getScore() {
        return score;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean matchesPayload(UUID playerId, String gameId, int season, long score) {
        return this.playerId.equals(playerId)
                && this.gameId.equals(gameId)
                && this.season == season
                && this.score == score;
    }
}
