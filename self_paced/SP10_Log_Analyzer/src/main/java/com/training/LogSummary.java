package com.training;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * The totals for one or more files. Each file gets its own summary, used by one thread only,
 * and the summaries are added together at the end. That way no locks are needed.
 */
public class LogSummary {
    private final Map<LogLevel, Long> countByLevel = new EnumMap<>(LogLevel.class);
    private final Map<String, Long> errorsByService = new HashMap<>();
    private final Map<Integer, Long> countByHour = new TreeMap<>();      // hour of the day, 0 to 23
    private long badLines = 0;

    void add(LogEntry entry) {
        countByLevel.merge(entry.level(), 1L, Long::sum);
        countByHour.merge(entry.time().getHour(), 1L, Long::sum);
        if (entry.level() == LogLevel.ERROR) {
            errorsByService.merge(entry.service(), 1L, Long::sum);
        }
    }

    void addBadLine() {
        badLines++;
    }

    LogSummary merge(LogSummary other) {
        other.countByLevel.forEach((level, count) -> countByLevel.merge(level, count, Long::sum));
        other.errorsByService.forEach((service, count) -> errorsByService.merge(service, count, Long::sum));
        other.countByHour.forEach((hour, count) -> countByHour.merge(hour, count, Long::sum));
        badLines += other.badLines;
        return this;
    }

    public long count(LogLevel level) {
        return countByLevel.getOrDefault(level, 0L);
    }

    public long badLines() {
        return badLines;
    }

    /** Most errors first. Services with the same number are in alphabetical order. */
    public List<Map.Entry<String, Long>> topServicesByErrors(int howMany) {
        return errorsByService.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(howMany)
                .toList();
    }

    /** The hour of the day with the most lines, or -1 if there are none. The earlier hour wins a tie. */
    public int busiestHour() {
        int busiest = -1;
        for (int hour : countByHour.keySet()) {
            if (busiest == -1 || countByHour.get(hour) > countByHour.get(busiest)) {
                busiest = hour;
            }
        }
        return busiest;
    }

    public long countInHour(int hour) {
        return countByHour.getOrDefault(hour, 0L);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof LogSummary other
                && badLines == other.badLines
                && countByLevel.equals(other.countByLevel)
                && errorsByService.equals(other.errorsByService)
                && countByHour.equals(other.countByHour);
    }

    @Override
    public int hashCode() {
        return Objects.hash(countByLevel, errorsByService, countByHour, badLines);
    }
}
