package com.training;

import java.math.BigDecimal;

// Model: one product. EL reads a record's parts by name, so ${product.name} calls name().
public record Product(String name, BigDecimal price, int stock) {
}
