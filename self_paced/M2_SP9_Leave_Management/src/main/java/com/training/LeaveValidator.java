package com.training;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

// Checks the apply form on the server. "today" is passed in, so the tests can choose the date.
public final class LeaveValidator {
    static final int MAX_CALENDAR_DAYS = 30;

    private LeaveValidator() {
    }

    // either errors (field -> message) or the checked values
    public record Result(Map<String, String> errors, LeaveType type, LocalDate from, LocalDate to, int days) {
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    public static Result validate(LeaveForm form, LocalDate today) {
        Map<String, String> errors = new LinkedHashMap<>();

        LeaveType type = null;
        try {
            type = LeaveType.valueOf(form.type());
        } catch (IllegalArgumentException e) {           // empty, or a value that isn't in the list
            errors.put("type", "Please choose a leave type.");
        }

        LocalDate from = date(form.from(), "from", "start", errors);
        LocalDate to = date(form.to(), "to", "end", errors);
        if (from != null && from.isBefore(today)) {
            errors.put("from", "The start date can't be in the past.");
        } else if (from != null && from.isAfter(today.plusYears(1))) {
            errors.put("from", "You can apply at most one year ahead.");
        }
        int days = 0;
        if (from != null && to != null && !errors.containsKey("from")) {
            if (to.isBefore(from)) {
                errors.put("to", "The end date can't be before the start date.");
            } else if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_CALENDAR_DAYS) {
                errors.put("to", "One request can cover at most " + MAX_CALENDAR_DAYS + " days.");
            } else {
                days = workingDays(from, to);
                if (days == 0) {
                    errors.put("to", "Those dates are all on a weekend, so no leave is needed.");
                }
            }
        }

        if (form.reason().length() < 5) {
            errors.put("reason", "Please give a reason (at least 5 characters).");
        } else if (form.reason().length() > 500) {
            errors.put("reason", "Please keep the reason under 500 characters.");
        }
        return new Result(errors, type, from, to, days);
    }

    // Monday to Friday between the two dates, both included
    public static int workingDays(LocalDate from, LocalDate to) {
        int days = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                days++;
            }
        }
        return days;
    }

    private static LocalDate date(String value, String field, String word, Map<String, String> errors) {
        if (value.isEmpty()) {
            errors.put(field, "Please choose the " + word + " date.");
            return null;
        }
        try {
            return LocalDate.parse(value);                // the format a date input sends: 2026-12-24
        } catch (DateTimeParseException e) {
            errors.put(field, "Please enter the " + word + " date as yyyy-mm-dd.");
            return null;
        }
    }
}
