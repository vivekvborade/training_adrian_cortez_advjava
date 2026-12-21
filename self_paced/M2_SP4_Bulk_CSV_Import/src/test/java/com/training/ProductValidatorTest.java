package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProductValidatorTest {
    @Test
    void acceptsAGoodRow() {
        ProductValidator.Result result = new ProductValidator().check("prd-00001, \"Cable, USB-C 1\" ,Electronics,199.50,12");

        assertTrue(result.ok());
        assertEquals(new Product("PRD-00001", "Cable, USB-C 1", "Electronics", new BigDecimal("199.50"), 12), result.product());
    }

    // each row is: the CSV line | words that should appear in the reason
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "PRD-00001,Lamp,Home,10                 | columns",
            "PRD-00001,Lamp,Home,10,1,extra         | columns",
            "BAD,Lamp,Home,10,1                     | SKU",
            "PRD-00001,,Home,10,1                   | name",
            "PRD-00001,Lamp,,10,1                   | category",
            "PRD-00001,Lamp,Home,free,1             | price is not a number",
            "PRD-00001,Lamp,Home,0,1                | price must be",
            "PRD-00001,Lamp,Home,-5,1               | price must be",
            "PRD-00001,Lamp,Home,1.999,1            | price must be",
            "PRD-00001,Lamp,Home,1000000.01,1       | price must be",
            "PRD-00001,Lamp,Home,10,lots            | quantity is not",
            "PRD-00001,Lamp,Home,10,-1              | negative",
            "PRD-00001,\"Lamp,Home,10,1             | quote"})
    void rejectsBadRows(String line, String expectedReason) {
        ProductValidator.Result result = new ProductValidator().check(line.trim());

        assertFalse(result.ok());
        assertTrue(result.reason().contains(expectedReason.trim()), result.reason());
    }

    @Test
    void rejectsADuplicateSku() {
        ProductValidator validator = new ProductValidator();

        assertTrue(validator.check("PRD-00001,Lamp,Home,10,1").ok());
        assertFalse(validator.check("prd-00001,Other lamp,Home,12,3").ok());
    }

    @Test
    void aBadRowDoesNotUseUpItsSku() {
        ProductValidator validator = new ProductValidator();

        assertFalse(validator.check("PRD-00001,,Home,10,1").ok());       // bad name
        assertTrue(validator.check("PRD-00001,Lamp,Home,10,1").ok());    // the same SKU, now fine
    }
}
