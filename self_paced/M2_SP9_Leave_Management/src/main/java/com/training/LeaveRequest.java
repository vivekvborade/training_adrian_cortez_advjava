package com.training;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// One leave request, as the pages show it (with the names joined in)
public record LeaveRequest(int id, String employeeName, LeaveType type, LocalDate fromDate, LocalDate toDate,
                           int days, String reason, LeaveStatus status, String managerComment,
                           String decidedByName, LocalDateTime createdAt) {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH);

    public static String format(LocalDate date) {
        return date.format(DAY);
    }

    public String fromText() {
        return fromDate.format(DAY);
    }

    public String toText() {
        return toDate.format(DAY);
    }
}
