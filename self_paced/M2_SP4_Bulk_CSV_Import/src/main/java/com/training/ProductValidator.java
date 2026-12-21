package com.training;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Checks one row of products.csv. A rejected row gets a reason that goes into rejected.csv.
// One validator is used for one file, because it remembers the SKUs it has seen.
public class ProductValidator {
    public static final int COLUMNS = 5;                 // sku,name,category,price,quantity
    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000");

    private final Set<String> seenSkus = new HashSet<>();

    // the result of checking one line: either a product or a reason
    public record Result(Product product, String reason) {
        public boolean ok() {
            return product != null;
        }
    }

    public Result check(String line) {
        List<String> f;
        try {
            f = CsvLine.split(line);
        } catch (IllegalArgumentException e) {
            return reject(e.getMessage());
        }
        if (f.size() != COLUMNS) {
            return reject("expected " + COLUMNS + " columns but found " + f.size());
        }

        String sku = f.get(0).trim().toUpperCase();
        String name = f.get(1).trim();
        String category = f.get(2).trim();
        if (!sku.matches("[A-Z]{3}-\\d{5}")) {
            return reject("SKU must look like ABC-12345");
        }
        if (name.isEmpty() || name.length() > 100) {
            return reject("name must be 1 to 100 characters");
        }
        if (category.isEmpty() || category.length() > 50) {
            return reject("category must be 1 to 50 characters");
        }

        BigDecimal price;
        try {
            price = new BigDecimal(f.get(3).trim());
        } catch (NumberFormatException e) {
            return reject("price is not a number");
        }
        if (price.signum() <= 0 || price.compareTo(MAX_PRICE) > 0 || price.stripTrailingZeros().scale() > 2) {
            return reject("price must be more than 0, at most 1,000,000, with at most 2 decimals");
        }

        int quantity;
        try {
            quantity = Integer.parseInt(f.get(4).trim());
        } catch (NumberFormatException e) {
            return reject("quantity is not a whole number");
        }
        if (quantity < 0) {
            return reject("quantity can't be negative");
        }

        // checked last, so a row that is bad for another reason doesn't use up the SKU
        if (!seenSkus.add(sku)) {
            return reject("SKU " + sku + " appears more than once");
        }
        return new Result(new Product(sku, name, category, price, quantity), null);
    }

    private static Result reject(String reason) {
        return new Result(null, reason);
    }
}
