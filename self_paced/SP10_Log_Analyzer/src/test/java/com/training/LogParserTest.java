package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class LogParserTest {
    @Test
    void readsEveryPartOfALine() {
        LogEntry expected = new LogEntry(
                LocalDateTime.of(2026, 10, 1, 10, 15, 32), LogLevel.ERROR, "PaymentService", "Timeout");

        assertEquals(Optional.of(expected), LogParser.parse("2026-10-01 10:15:32 ERROR PaymentService Timeout"));
    }

    @Test
    void keepsSpacesInTheMessage() {
        LogEntry entry = LogParser.parse("2026-10-01 10:15:32 WARN UserService Disk is  almost full").orElseThrow();

        assertEquals("Disk is  almost full", entry.message());
    }

    @ParameterizedTest
    @EnumSource(LogLevel.class)
    void readsEveryLevel(LogLevel level) {
        LogEntry entry = LogParser.parse("2026-10-01 10:15:32 " + level + " UserService Hello").orElseThrow();

        assertEquals(level, entry.level());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "hello",
            "2026-10-01 10:15:32 ERROR PaymentService",              // no message
            "2026-10-01 10:15:32 ERROR PaymentService ",             // empty message
            "2026-10-01 10:15:32 ERROR  Timeout now",                // empty service
            "2026-10-01 10:15:32 FATAL PaymentService Timeout",      // unknown level
            "2026-10-01 10:15:32 error PaymentService Timeout",      // levels are in capitals
            "2026-02-30 10:15:32 ERROR PaymentService Timeout",      // no such day
            "2026-10-01 25:15:32 ERROR PaymentService Timeout",      // no such hour
            "01/10/2026 10:15:32 ERROR PaymentService Timeout" })    // wrong date format
    void rejectsBadLines(String line) {
        assertEquals(Optional.empty(), LogParser.parse(line));
    }
}
