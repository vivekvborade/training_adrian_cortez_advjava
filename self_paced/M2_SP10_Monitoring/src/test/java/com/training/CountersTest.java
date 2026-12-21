package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class CountersTest {
    @Test
    void activeUsersGoUpAndDownAndThePeakIsKept() {
        SessionCounter users = new SessionCounter();
        users.started();
        users.started();
        users.started();
        users.ended();

        assertEquals(2, users.getActive());
        assertEquals(3, users.getPeak());
        assertEquals(3, users.getTotal());
    }

    @Test
    void activeUsersNeverGoBelowZero() {
        SessionCounter users = new SessionCounter();
        users.ended();      // a session from before a restart can end after it
        assertEquals(0, users.getActive());
    }

    @Test
    void manySessionsAtTheSameTimeAreAllCounted() throws Exception {
        SessionCounter users = new SessionCounter();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            List<Future<?>> jobs = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                jobs.add(pool.submit(() -> {
                    for (int n = 0; n < 10_000; n++) {
                        users.started();
                    }
                    for (int n = 0; n < 5_000; n++) {
                        users.ended();
                    }
                }));
            }
            for (Future<?> job : jobs) {
                job.get();
            }
        }
        assertEquals(40_000, users.getActive());
        assertEquals(80_000, users.getTotal());
    }

    @Test
    void requestStatsAddUp() {
        RequestStats stats = new RequestStats();
        stats.record("GET /a -> 200 in 10 ms", 200, 10);
        stats.record("GET /b -> 404 in 2 ms", 404, 2);
        stats.record("GET /c -> 500 in 30 ms", 500, 30);

        assertEquals(3, stats.getRequests());
        assertEquals(14, stats.getAverageMillis());
        assertEquals(30, stats.getSlowestMillis());
        assertEquals(1, stats.getServerErrors());
        assertEquals("GET /c -> 500 in 30 ms", stats.getRecent().get(0));   // newest first
    }

    @Test
    void onlyTheLatestRequestsAreKept() {
        RequestStats stats = new RequestStats();
        for (int i = 1; i <= 40; i++) {
            stats.record("request " + i, 200, 1);
        }
        assertEquals(RequestStats.RECENT, stats.getRecent().size());
        assertEquals("request 40", stats.getRecent().get(0));
        assertEquals(0, new RequestStats().getAverageMillis());             // no division by zero
    }
}
