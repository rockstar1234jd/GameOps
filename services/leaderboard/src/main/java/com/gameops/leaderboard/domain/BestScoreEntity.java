package com.gameops.leaderboard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

@Entity
@Table(name = "best_scores")
public class BestScoreEntity implements Persistable<BestScoreId> {

    @EmbeddedId
    private BestScoreId id;

    @Column(name = "score", nullable = false)
    private long score;

    @Column(name = "achieved_at", nullable = false)
    private Instant achievedAt;

    @Transient
    private boolean isNew = true;

    protected BestScoreEntity() {
    }

    public BestScoreEntity(BestScoreId id, long score, Instant achievedAt) {
        this.id = id;
        this.score = score;
        this.achievedAt = achievedAt;
        this.isNew = true;
    }

    @Override
    public BestScoreId getId() {
        return id;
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

    public long getScore() {
        return score;
    }

    public Instant getAchievedAt() {
        return achievedAt;
    }

    /**
     * Updates best score only when the incoming score strictly beats the stored personal best,
     * preserving the earlier achievedAt timestamp on ties.
     */
    public boolean updateIfHigher(long candidateScore, Instant now) {
        if (candidateScore > this.score) {
            this.score = candidateScore;
            this.achievedAt = now;
            return true;
        }
        return false;
    }
}
