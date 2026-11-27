package com.gameops.leaderboard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class BestScoreId implements Serializable {

    @Column(name = "player_id", nullable = false, updatable = false)
    private UUID playerId;

    @Column(name = "game_id", nullable = false, updatable = false, length = 64)
    private String gameId;

    @Column(name = "season", nullable = false, updatable = false)
    private int season;

    protected BestScoreId() {
    }

    public BestScoreId(UUID playerId, String gameId, int season) {
        this.playerId = playerId;
        this.gameId = gameId;
        this.season = season;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BestScoreId that)) return false;
        return season == that.season
                && Objects.equals(playerId, that.playerId)
                && Objects.equals(gameId, that.gameId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId, gameId, season);
    }
}
