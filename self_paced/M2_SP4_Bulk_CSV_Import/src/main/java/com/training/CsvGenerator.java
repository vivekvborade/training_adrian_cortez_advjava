package com.training;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

// Writes a products.csv with made-up products. About 1 row in 50 is bad on purpose,
// so the validation has something to catch.
public final class CsvGenerator {
    private static final String[] CATEGORIES = {"Electronics", "Books", "Kitchen", "Toys", "Garden", "Office"};
    private static final String[] NAMES = {"Lamp", "Notebook", "Kettle", "Robot", "Hose", "Stapler",
            "Cable, USB-C", "Mug \"Best Coder\"", "Chair", "Headphones"};

    private CsvGenerator() {
    }

    public static void write(Path file, int rows) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Random random = new Random(7);                   // a fixed seed: the same file every time
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            out.write("sku,name,category,price,quantity");
            out.newLine();
            for (int i = 1; i <= rows; i++) {
                String sku = "PRD-" + String.format("%05d", i);
                String name = NAMES[random.nextInt(NAMES.length)] + " " + i;
                String category = CATEGORIES[random.nextInt(CATEGORIES.length)];
                String price = BigDecimal.valueOf(random.nextInt(500_000) + 100, 2).toPlainString();
                String quantity = String.valueOf(random.nextInt(1000));

                if (random.nextInt(50) == 0) {           // spoil this row in one of several ways
                    switch (random.nextInt(7)) {
                        case 0 -> name = "";
                        case 1 -> price = "-" + price;
                        case 2 -> price = "free";
                        case 3 -> quantity = "lots";
                        case 4 -> sku = "PRD-" + String.format("%05d", i - 1);    // a duplicate
                        case 5 -> sku = "BAD";
                        default -> category = "";
                    }
                }
                out.write(String.join(",", sku, CsvLine.quote(name), category, price, quantity));
                out.newLine();
            }
            out.write("PRD-99999,Broken row with too few columns");  // one more bad row at the end
            out.newLine();
        }
    }
}
