package com.gameops.leaderboard.repository;

import com.gameops.leaderboard.domain.ScoreEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreEventRepository extends JpaRepository<ScoreEventEntity, String> {
}
