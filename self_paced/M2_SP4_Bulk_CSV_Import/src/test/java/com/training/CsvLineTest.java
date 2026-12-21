package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvLineTest {
    @Test
    void splitsSimpleFields() {
        assertEquals(List.of("a", "b", "c"), CsvLine.split("a,b,c"));
    }

    @Test
    void keepsCommasInsideQuotes() {
        assertEquals(List.of("PRD-00001", "Cable, USB-C", "5"), CsvLine.split("PRD-00001,\"Cable, USB-C\",5"));
    }

    @Test
    void turnsDoubledQuotesIntoOne() {
        assertEquals(List.of("Mug \"Best Coder\""), CsvLine.split("\"Mug \"\"Best Coder\"\"\""));
    }

    @Test
    void keepsEmptyFields() {
        assertEquals(List.of("", "b", ""), CsvLine.split(",b,"));
    }

    @Test
    void anUnclosedQuoteIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> CsvLine.split("\"never closed,5"));
    }

    @Test
    void quoteAndSplitAreOpposites() {
        String tricky = "He said \"hi\", then left";
        assertEquals(List.of(tricky, "x"), CsvLine.split(CsvLine.quote(tricky) + ",x"));
    }
}
