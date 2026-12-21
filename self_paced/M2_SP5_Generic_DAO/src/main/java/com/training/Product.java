package com.training;

import java.math.BigDecimal;

// Many products belong to one category (categoryId)
public record Product(int id, int categoryId, String name, BigDecimal price, int quantity) {
    Product withId(int newId) {
        return new Product(newId, categoryId, name, price, quantity);
    }
}
