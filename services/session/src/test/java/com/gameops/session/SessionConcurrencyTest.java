package com.gameops.session;

import com.gameops.common.error.ConflictException;
import com.gameops.session.api.SessionResponse;
import com.gameops.session.service.SessionService;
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
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class SessionConcurrencyTest {

    @Autowired
    private SessionService sessionService;

    @Test
    void concurrentJoinsStrictlyEnforceSessionCapacity() throws Exception {
        UUID owner = UUID.randomUUID();
        SessionResponse created = sessionService.createSession(owner, 3);
        UUID sessionId = created.id();

        int contenders = 10;
        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        CountDownLatch ready = new CountDownLatch(contenders);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger joined = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Callable<Void>> tasks = new ArrayList<>();

        for (int i = 0; i < contenders; i++) {
            UUID playerId = UUID.randomUUID();
            tasks.add(() -> {
                ready.countDown();
                start.await();
                try {
                    sessionService.joinSession(sessionId, playerId);
                    joined.incrementAndGet();
                } catch (ConflictException ex) {
                    assertThat(ex.getCode()).isEqualTo("SESSION_FULL");
                    rejected.incrementAndGet();
                }
                return null;
            });
        }

        List<Future<Void>> futures = new ArrayList<>();
        for (Callable<Void> task : tasks) {
            futures.add(pool.submit(task));
        }
        ready.await();
        start.countDown();

        for (Future<Void> f : futures) {
            f.get();
        }
        pool.shutdown();

        SessionResponse finalState = sessionService.getSession(sessionId);
        assertThat(joined.get()).isEqualTo(3);
        assertThat(rejected.get()).isEqualTo(7);
        assertThat(finalState.memberCount()).isEqualTo(3);
        assertThat(finalState.members()).hasSize(3);
    }
}
