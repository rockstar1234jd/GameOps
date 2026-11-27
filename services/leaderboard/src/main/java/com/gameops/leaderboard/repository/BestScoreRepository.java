package com.gameops.leaderboard.repository;

import com.gameops.leaderboard.domain.BestScoreEntity;
import com.gameops.leaderboard.domain.BestScoreId;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BestScoreRepository extends JpaRepository<BestScoreEntity, BestScoreId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BestScoreEntity b WHERE b.id = :id")
    Optional<BestScoreEntity> findByIdForUpdate(@Param("id") BestScoreId id);

    Page<BestScoreEntity> findByIdGameIdAndIdSeasonOrderByScoreDescAchievedAtAscIdPlayerIdAsc(
            String gameId,
            int season,
            Pageable pageable
    );
}
