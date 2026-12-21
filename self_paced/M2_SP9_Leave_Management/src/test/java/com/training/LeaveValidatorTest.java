package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LeaveValidatorTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);   // a Monday

    private static LeaveValidator.Result check(String type, String from, String to, String reason) {
        return LeaveValidator.validate(new LeaveForm(type, from, to, reason), TODAY);
    }

    @Test
    void aGoodRequestCountsOnlyWorkingDays() {
        LeaveValidator.Result r = check("CASUAL", "2026-12-21", "2026-12-27", "Family function");   // Mon to Sun

        assertTrue(r.ok(), r.errors().toString());
        assertEquals(5, r.days());
        assertEquals(LeaveType.CASUAL, r.type());
    }

    // from | to | working days
    @ParameterizedTest
    @CsvSource({"2026-12-21, 2026-12-21, 1", "2026-12-25, 2026-12-28, 2", "2026-12-21, 2027-01-01, 10", "2026-12-26, 2026-12-27, 0"})
    void workingDaysSkipWeekends(String from, String to, int days) {
        assertEquals(days, LeaveValidator.workingDays(LocalDate.parse(from), LocalDate.parse(to)));
    }

    @Test
    void anEmptyFormHasAnErrorForEveryField() {
        assertEquals(List.of("type", "from", "to", "reason"), List.copyOf(check("", "", "", "").errors().keySet()));
    }

    // type | from | to | reason | the field that is wrong | words in the message
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "HOLIDAY | 2026-12-22 | 2026-12-22 | Trip home   | type   | leave type",
            "SICK    | 2026-12-20 | 2026-12-22 | Fever       | from   | past",
            "SICK    | 22/12/2026 | 2026-12-22 | Fever       | from   | yyyy-mm-dd",
            "SICK    | 2028-01-03 | 2028-01-03 | Fever       | from   | one year",
            "SICK    | 2026-12-23 | 2026-12-22 | Fever       | to     | before the start",
            "EARNED  | 2026-12-21 | 2027-01-20 | Long trip   | to     | at most 30",
            "CASUAL  | 2026-12-26 | 2026-12-27 | Weekend     | to     | weekend",
            "CASUAL  | 2026-12-22 | 2026-12-22 | Hi          | reason | at least 5"})
    void badRequestsAreRefused(String type, String from, String to, String reason, String field, String words) {
        LeaveValidator.Result r = check(type, from, to, reason);

        assertEquals(List.of(field), List.copyOf(r.errors().keySet()), r.errors().toString());
        assertTrue(r.errors().get(field).contains(words), r.errors().get(field));
    }

    @Test
    void exactlyThirtyDaysIsAllowed() {
        assertTrue(check("EARNED", "2026-12-21", "2027-01-19", "Long trip home").ok());
    }

    @Test
    void aReasonOver500CharactersIsRefused() {
        assertEquals(List.of("reason"), List.copyOf(check("SICK", "2026-12-22", "2026-12-22", "x".repeat(501)).errors().keySet()));
    }
}
