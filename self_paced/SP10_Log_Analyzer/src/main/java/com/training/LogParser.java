package com.training;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Optional;

/** Turns a line like "2026-10-01 10:15:32 ERROR PaymentService Timeout" into a LogEntry. */
public final class LogParser {
    // STRICT rejects impossible dates such as February 30
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    private LogParser() {
    }

    /** Returns empty if the line is not in the right format. */
    public static Optional<LogEntry> parse(String line) {
        // 5 parts at most, so the message keeps its own spaces
        String[] parts = line.split(" ", 5);
        if (parts.length < 5 || parts[3].isBlank() || parts[4].isBlank()) {
            return Optional.empty();
        }
        try {
            LocalDateTime time = LocalDateTime.parse(parts[0] + " " + parts[1], TIME);
            LogLevel level = LogLevel.valueOf(parts[2]);
            return Optional.of(new LogEntry(time, level, parts[3], parts[4]));
        } catch (DateTimeException | IllegalArgumentException e) {   // bad time, or unknown level
            return Optional.empty();
        }
    }
}
