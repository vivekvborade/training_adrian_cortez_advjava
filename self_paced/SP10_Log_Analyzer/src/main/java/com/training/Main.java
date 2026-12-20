package com.training;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);
    private static final int FILES = 10;
    private static final int LINES_PER_FILE = 50_000;
    private static final int ROUNDS = 7;

    public static void main(String[] args) {
        Path folder = Path.of(args.length > 0 ? args[0] : "logs");
        int threads = Math.min(FILES, Runtime.getRuntime().availableProcessors());

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            log.info("Writing {} files of {} lines to {}", FILES, LINES_PER_FILE, folder);
            List<Path> files = LogGenerator.generate(folder, FILES, LINES_PER_FILE);

            LogSummary sequential = LogAnalyzer.analyzeSequentially(files);
            LogSummary parallel = LogAnalyzer.analyzeInParallel(files, pool);
            if (!sequential.equals(parallel)) {
                log.error("The two ways gave different results");
                return;
            }
            printReport(parallel);
            compareTimes(files, pool, threads);
        } catch (IOException | RuntimeException e) {
            log.error("Could not analyze the logs", e);
        }
    }

    private static void printReport(LogSummary summary) {
        log.info("Lines per level:");
        for (LogLevel level : LogLevel.values()) {
            log.info("  {}: {}", level, summary.count(level));
        }
        log.info("Top 5 services by errors:");
        summary.topServicesByErrors(5).forEach(e -> log.info("  {}: {}", e.getKey(), e.getValue()));

        int hour = summary.busiestHour();
        log.info("Busiest hour: {}:00 to {}:59 ({} lines)", hour, hour, summary.countInHour(hour));
        if (summary.badLines() > 0) {
            log.warn("Lines that could not be read: {}", summary.badLines());
        }
    }

    // Both ways have already run once, so Java is warmed up. The middle time of several
    // rounds is fairer than a single one.
    private static void compareTimes(List<Path> files, ExecutorService pool, int threads) {
        long[] sequential = new long[ROUNDS];
        long[] parallel = new long[ROUNDS];
        for (int i = 0; i < ROUNDS; i++) {
            sequential[i] = time(() -> LogAnalyzer.analyzeSequentially(files));
            parallel[i] = time(() -> LogAnalyzer.analyzeInParallel(files, pool));
        }
        Arrays.sort(sequential);
        Arrays.sort(parallel);
        double slow = sequential[ROUNDS / 2] / 1_000_000.0;
        double fast = parallel[ROUNDS / 2] / 1_000_000.0;

        log.info("Sequential: {} ms", String.format("%.0f", slow));
        log.info("Parallel  : {} ms with {} threads", String.format("%.0f", fast), threads);
        log.info("Sequential time / parallel time = {}", String.format("%.1f", slow / fast));
    }

    private static long time(Runnable work) {
        long start = System.nanoTime();
        work.run();
        return System.nanoTime() - start;
    }
}
