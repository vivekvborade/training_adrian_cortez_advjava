package com.training;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Writes made-up log files, one for each day. */
public final class LogGenerator {
    private static final LocalDate FIRST_DAY = LocalDate.of(2026, 10, 1);

    // a name that appears more often is picked more often
    private static final String[] SERVICES = {
            "PaymentService", "PaymentService", "PaymentService", "PaymentService",
            "OrderService", "OrderService", "OrderService",
            "InventoryService", "InventoryService", "InventoryService",
            "UserService", "UserService", "EmailService", "EmailService",
            "SearchService", "ReportService" };
    private static final String[] ERRORS = { "Timeout", "Connection refused", "Database not available" };
    private static final String[] MESSAGES = { "Request completed", "Cache refreshed", "User logged in" };

    private LogGenerator() {
    }

    public static List<Path> generate(Path folder, int files, int linesPerFile) throws IOException {
        Files.createDirectories(folder);
        Random random = new Random(42);                  // a fixed seed gives the same files every run
        List<Path> paths = new ArrayList<>();
        for (int i = 0; i < files; i++) {
            LocalDate day = FIRST_DAY.plusDays(i);
            Path file = folder.resolve("app-" + day + ".log");
            writeFile(file, day, linesPerFile, random);
            paths.add(file);
        }
        return paths;
    }

    private static void writeFile(Path file, LocalDate day, int lines, Random random) throws IOException {
        // sorted, because real log lines are in time order
        int[] seconds = random.ints(lines, 0, 24 * 60 * 60).map(s -> moveToBusyTime(s, random)).sorted().toArray();

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            for (int s : seconds) {
                LogLevel level = randomLevel(random);
                String service = SERVICES[random.nextInt(SERVICES.length)];
                String[] messages = level == LogLevel.ERROR ? ERRORS : MESSAGES;
                String message = messages[random.nextInt(messages.length)];
                writer.write(String.format("%s %02d:%02d:%02d %s %s %s",
                        day, s / 3600, s / 60 % 60, s % 60, level, service, message));
                writer.newLine();
            }
        }
    }

    // moves 1 line in 10 to between 18:00 and 18:59, so that there is a clear busiest hour
    private static int moveToBusyTime(int second, Random random) {
        return random.nextInt(10) == 0 ? 18 * 3600 + second % 3600 : second;
    }

    private static LogLevel randomLevel(Random random) {
        int n = random.nextInt(100);
        if (n < 10) return LogLevel.ERROR;               // 10%
        if (n < 25) return LogLevel.WARN;                // 15%
        if (n < 45) return LogLevel.DEBUG;               // 20%
        return LogLevel.INFO;                            // 55%
    }
}
