package com.training;

import java.math.BigDecimal;

// One valid row of products.csv
public record Product(String sku, String name, String category, BigDecimal price, int quantity) {
}
