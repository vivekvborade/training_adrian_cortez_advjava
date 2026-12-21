package com.training;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAccumulator;

// Totals for the admin page, filled in by LoggingFilter. Many requests run at the same time
// (one thread each), so only thread-safe types are used.
public class RequestStats {
    static final int RECENT = 15;

    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong totalMillis = new AtomicLong();
    private final AtomicLong serverErrors = new AtomicLong();
    private final LongAccumulator slowest = new LongAccumulator(Math::max, 0);
    private final Deque<String> recent = new ConcurrentLinkedDeque<>();

    public void record(String line, int status, long millis) {
        requests.incrementAndGet();
        totalMillis.addAndGet(millis);
        slowest.accumulate(millis);
        if (status >= 500) {
            serverErrors.incrementAndGet();
        }
        recent.addFirst(line);
        while (recent.size() > RECENT) {
            recent.pollLast();
        }
    }

    // getters for the JSP: ${stats.requests} and so on
    public long getRequests() {
        return requests.get();
    }

    public long getAverageMillis() {
        long count = requests.get();
        return count == 0 ? 0 : totalMillis.get() / count;
    }

    public long getSlowestMillis() {
        return slowest.get();
    }

    public long getServerErrors() {
        return serverErrors.get();
    }

    public List<String> getRecent() {
        return new ArrayList<>(recent);
    }
}
