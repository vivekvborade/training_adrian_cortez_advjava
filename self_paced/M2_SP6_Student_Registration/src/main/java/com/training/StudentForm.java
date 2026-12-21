package com.training;

import java.util.Locale;

// What the user typed into the form, already trimmed. It is kept even when it's wrong,
// so the form can be shown again with the same values.
public record StudentForm(String name, String email, String course, String phone) {
    public StudentForm {
        name = clean(name);
        email = clean(email);
        course = clean(course);
        phone = clean(phone);
    }

    // the way it is saved: email in lowercase (so Ann@X.com and ann@x.com are the same), phone as 10 digits
    public StudentForm normalized() {
        return new StudentForm(name, email.toLowerCase(Locale.ROOT), course, StudentValidator.phoneDigits(phone));
    }

    public static StudentForm empty() {
        return new StudentForm("", "", "", "");
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");  // a missing field counts as empty
    }
}
