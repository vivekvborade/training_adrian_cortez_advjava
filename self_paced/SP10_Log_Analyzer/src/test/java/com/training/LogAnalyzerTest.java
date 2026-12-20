package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LogAnalyzerTest {
    @TempDir
    Path folder;                     // JUnit makes this folder, and deletes it afterwards

    private Path write(String name, String... lines) throws IOException {
        return Files.write(folder.resolve(name), List.of(lines));
    }

    @Test
    void addsUpSeveralFiles() throws IOException {
        Path one = write("one.log",
                "2026-10-01 09:00:00 ERROR B Timeout",
                "2026-10-01 10:00:00 ERROR A Timeout",
                "2026-10-01 10:30:00 INFO A Fine",
                "not a log line");
        Path two = write("two.log",
                "2026-10-02 10:59:59 ERROR C Timeout",
                "2026-10-02 11:00:00 ERROR C Timeout");

        LogSummary summary = LogAnalyzer.analyzeSequentially(List.of(one, two));

        assertEquals(4, summary.count(LogLevel.ERROR));
        assertEquals(1, summary.count(LogLevel.INFO));
        assertEquals(0, summary.count(LogLevel.DEBUG));
        assertEquals(1, summary.badLines());
        assertEquals(10, summary.busiestHour());
        assertEquals(3, summary.countInHour(10));
        assertEquals(List.of(Map.entry("C", 2L), Map.entry("A", 1L)), summary.topServicesByErrors(2));
    }

    @Test
    void parallelGivesTheSameAnswerAsSequential() throws IOException {
        List<Path> files = LogGenerator.generate(folder, 4, 1000);

        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            LogSummary parallel = LogAnalyzer.analyzeInParallel(files, pool);
            assertEquals(LogAnalyzer.analyzeSequentially(files), parallel);
            assertEquals(0, parallel.badLines());
        }
    }

    @Test
    void anEmptyFileHasNoBusiestHour() throws IOException {
        assertEquals(-1, LogAnalyzer.analyzeFile(write("empty.log")).busiestHour());
    }

    @Test
    void aMissingFileIsReported() {
        assertThrows(UncheckedIOException.class, () -> LogAnalyzer.analyzeFile(folder.resolve("missing.log")));
    }
}
