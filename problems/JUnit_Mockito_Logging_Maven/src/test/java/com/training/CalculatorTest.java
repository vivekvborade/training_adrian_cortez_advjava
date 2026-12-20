package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

// 21.1: tests for add, subtract and divide
class CalculatorTest {
    private final Calculator calculator = new Calculator();

    @Test
    void addsTwoNumbers() {
        assertEquals(5, calculator.add(2, 3));           // expected first, then actual
    }

    @Test
    void subtractsTwoNumbers() {
        assertEquals(-1, calculator.subtract(2, 3));
    }

    @Test
    void dividesTwoNumbers() {
        assertEquals(5, calculator.divide(10, 2));
    }
}
