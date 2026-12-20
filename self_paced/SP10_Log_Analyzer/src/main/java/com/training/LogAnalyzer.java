package com.training;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Stream;

public final class LogAnalyzer {
    private LogAnalyzer() {
    }

    /** Reads the files one after another. */
    public static LogSummary analyzeSequentially(List<Path> files) {
        LogSummary total = new LogSummary();
        for (Path file : files) {
            total.merge(analyzeFile(file));
        }
        return total;
    }

    /** Reads the files at the same time, one task for each file. */
    public static LogSummary analyzeInParallel(List<Path> files, ExecutorService pool) {
        // toList() starts every task before we wait for the first one
        List<CompletableFuture<LogSummary>> futures = files.stream()
                .map(file -> CompletableFuture.supplyAsync(() -> analyzeFile(file), pool))
                .toList();

        LogSummary total = new LogSummary();
        for (CompletableFuture<LogSummary> future : futures) {
            total.merge(future.join());                  // only this thread touches the total
        }
        return total;
    }

    static LogSummary analyzeFile(Path file) {
        LogSummary summary = new LogSummary();
        // Files.lines reads a little at a time, so a big file doesn't have to fit in memory
        try (Stream<String> lines = Files.lines(file)) {
            lines.forEach(line ->
                    LogParser.parse(line).ifPresentOrElse(summary::add, summary::addBadLine));
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file, e);
        }
        return summary;
    }
}
