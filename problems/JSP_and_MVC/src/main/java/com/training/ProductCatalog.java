package com.training;

import java.math.BigDecimal;
import java.util.List;

// Model: the products for 27.2 and 27.3. These are kept in memory; 27.4 uses the database.
final class ProductCatalog {
    private ProductCatalog() {
    }

    static List<Product> all() {
        return List.of(
                new Product("Laptop", new BigDecimal("55999.00"), 4),
                new Product("Mouse", new BigDecimal("499.00"), 0),
                new Product("Keyboard", new BigDecimal("1299.50"), 12),
                new Product("Monitor", new BigDecimal("8999.00"), 0),
                new Product("USB cable", new BigDecimal("199.00"), 50));
    }
}
