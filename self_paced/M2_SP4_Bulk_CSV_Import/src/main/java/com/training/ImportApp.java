package com.training;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// SP4: imports products.csv twice (one by one, then in batches of 500) and compares the times
public class ImportApp {
    private static final Logger log = LoggerFactory.getLogger(ImportApp.class);
    static final int ROWS = 10_000;
    static final int CHUNK = 500;
    static final int DETAILED_WARNINGS = 5;              // after this many, rejected rows are only counted

    public static void main(String[] args) {
        Path folder = Path.of(args.length > 0 ? args[0] : "data");
        Path csv = folder.resolve("products.csv");
        Path rejectedCsv = folder.resolve("rejected.csv");

        try {
            if (Files.notExists(csv)) {
                CsvGenerator.write(csv, ROWS);
                log.info("Created {} with {} rows", csv, ROWS);
            }

            List<Product> products = readAndValidate(csv, rejectedCsv);

            ProductImporter importer = new ProductImporter(Db.fromProperties());

            importer.resetTable();
            long oneByOne = time(() -> importer.oneByOne(products));
            int countOne = importer.count();

            importer.resetTable();
            long batched = time(() -> importer.inBatches(products, CHUNK));
            int countBatch = importer.count();

            log.info("One at a time    : {} rows in {} ms", countOne, oneByOne);
            log.info("Batches of {}   : {} rows in {} ms", CHUNK, countBatch, batched);
            log.info("Batches were {} times faster", String.format("%.1f", (double) oneByOne / Math.max(1, batched)));
            if (countOne != products.size() || countBatch != products.size()) {
                log.error("Expected {} rows each time", products.size());
            }
        } catch (IOException e) {
            log.error("Could not read or write a file: {}", e.getMessage());
        } catch (SQLException e) {
            log.error("Database error: {}", Db.explain(e));
        }
    }

    // reads every line, keeps the good ones and writes the bad ones (with the reason) to rejected.csv
    static List<Product> readAndValidate(Path csv, Path rejectedCsv) throws IOException {
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        ProductValidator validator = new ProductValidator();
        List<Product> good = new ArrayList<>();
        int rejected = 0;

        try (BufferedWriter out = Files.newBufferedWriter(rejectedCsv, StandardCharsets.UTF_8)) {
            out.write("line,reason,original");
            out.newLine();
            for (int i = 1; i < lines.size(); i++) {     // line 0 is the header
                String line = lines.get(i);
                if (line.isBlank()) {
                    continue;
                }
                ProductValidator.Result result = validator.check(line);
                if (result.ok()) {
                    good.add(result.product());
                } else {
                    rejected++;
                    int lineNumber = i + 1;              // as a text editor counts lines
                    if (rejected <= DETAILED_WARNINGS) {
                        log.warn("Skipping line {}: {}", lineNumber, result.reason());
                    }
                    out.write(lineNumber + "," + CsvLine.quote(result.reason()) + "," + CsvLine.quote(line));
                    out.newLine();
                }
            }
        }
        log.info("Read {} rows: {} valid, {} rejected (written to {})", good.size() + rejected, good.size(), rejected, rejectedCsv);
        return good;
    }

    @FunctionalInterface
    interface Work {
        void run() throws SQLException;
    }

    private static long time(Work work) throws SQLException {
        long start = System.nanoTime();
        work.run();
        return (System.nanoTime() - start) / 1_000_000;
    }
}
