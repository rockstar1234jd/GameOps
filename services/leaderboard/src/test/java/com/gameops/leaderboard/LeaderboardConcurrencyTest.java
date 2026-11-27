package com.gameops.leaderboard;

import com.gameops.leaderboard.api.ScoreSubmissionResponse;
import com.gameops.leaderboard.repository.BestScoreRepository;
import com.gameops.leaderboard.repository.ScoreEventRepository;
import com.gameops.leaderboard.service.ScoreIngestionCoordinator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class LeaderboardConcurrencyTest {

    @Autowired
    private ScoreIngestionCoordinator coordinator;

    @Autowired
    private ScoreEventRepository scoreEventRepository;

    @Autowired
    private BestScoreRepository bestScoreRepository;

    @BeforeEach
    void cleanDb() {
        bestScoreRepository.deleteAll();
        scoreEventRepository.deleteAll();
    }

    @Test
    void concurrentIdenticalScoreEventsDeduplicateSafely() throws Exception {
        UUID playerId = UUID.randomUUID();
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<ScoreSubmissionResponse>> tasks = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            tasks.add(() -> {
                ready.countDown();
                start.await();
                return coordinator.submitScore("race-evt-1", playerId, "apex", 1, 2500L);
            });
        }

        List<Future<ScoreSubmissionResponse>> futures = new ArrayList<>();
        for (Callable<ScoreSubmissionResponse> task : tasks) {
            futures.add(pool.submit(task));
        }
        ready.await();
        start.countDown();

        int createdCount = 0;
        int duplicateCount = 0;
        for (Future<ScoreSubmissionResponse> f : futures) {
            ScoreSubmissionResponse res = f.get();
            if (res.duplicate()) {
                duplicateCount++;
            } else {
                createdCount++;
            }
            assertThat(res.personalBest()).isEqualTo(2500L);
        }
        pool.shutdown();

        assertThat(createdCount).isEqualTo(1);
        assertThat(duplicateCount).isEqualTo(threads - 1);
        assertThat(scoreEventRepository.count()).isEqualTo(1);
    }
}
