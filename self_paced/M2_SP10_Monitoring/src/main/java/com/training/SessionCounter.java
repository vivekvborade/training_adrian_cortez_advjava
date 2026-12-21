package com.training;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

// The numbers behind "active users". ActiveUserListener calls these when Tomcat creates or
// ends a session; the admin page reads them.
public class SessionCounter {
    private final AtomicInteger active = new AtomicInteger();
    private final AtomicInteger peak = new AtomicInteger();
    private final AtomicLong total = new AtomicLong();

    public void started() {
        int now = active.incrementAndGet();
        peak.accumulateAndGet(now, Math::max);           // thread-safe "if now > peak, peak = now"
        total.incrementAndGet();
    }

    public void ended() {
        active.updateAndGet(n -> Math.max(0, n - 1));    // never below 0
    }

    public int getActive() {
        return active.get();
    }

    public int getPeak() {
        return peak.get();
    }

    public long getTotal() {
        return total.get();
    }
}
