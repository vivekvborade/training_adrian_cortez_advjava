package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CalculatorTest {
    private final Calculator calculator = new Calculator();

    // 21.1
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

    // 21.2
    @Test
    void dividingByZeroThrows() {
        assertThrows(ArithmeticException.class, () -> calculator.divide(10, 0));
    }
}
