package com.training;

import java.math.BigDecimal;

public record Product(int id, String name, BigDecimal price, int stock) {
}
