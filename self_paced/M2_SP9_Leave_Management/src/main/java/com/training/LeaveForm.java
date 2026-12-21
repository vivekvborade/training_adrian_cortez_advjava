package com.training;

// What was typed into the apply form, trimmed. Kept even when wrong, to fill the form again.
public record LeaveForm(String type, String from, String to, String reason) {
    public LeaveForm {
        type = clean(type);
        from = clean(from);
        to = clean(to);
        reason = clean(reason);
    }

    public static LeaveForm empty() {
        return new LeaveForm("", "", "", "");
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
