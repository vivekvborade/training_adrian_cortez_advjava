package com.training;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

// A saved order, read back from the database for the receipt page
public record Order(int id, LocalDateTime createdAt, BigDecimal total, List<Item> items) {
    // "20 Dec 2026, 21:16:41" for the receipt page
    public String createdAtText() {
        return createdAt.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss", Locale.ENGLISH));
    }

    public record Item(String name, int quantity, BigDecimal unitPrice) {
        public BigDecimal subtotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }
}
