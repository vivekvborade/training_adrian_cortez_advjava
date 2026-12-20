package com.training;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

// 21.2: dividing by zero must throw ArithmeticException
class DivideByZeroTest {
    private final Calculator calculator = new Calculator();

    @Test
    void dividingByZeroThrows() {
        assertThrows(ArithmeticException.class, () -> calculator.divide(10, 0));
    }
}
