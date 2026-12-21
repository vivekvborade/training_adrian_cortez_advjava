package com.training;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

// Checks every field on the server. Browser checks can be switched off or skipped (for example
// with curl), so the server must never trust what it receives.
public final class StudentValidator {
    public static final List<String> COURSES =
            List.of("Core Java", "Advanced Java", "Spring Boot", "Microservices", "React");

    private static final Pattern NAME = Pattern.compile("[\\p{L} .'-]{2,60}");
    private static final Pattern EMAIL =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");
    private static final Pattern MOBILE = Pattern.compile("[6-9]\\d{9}");   // an Indian mobile number

    private StudentValidator() {
    }

    // field name -> message. Empty means everything is fine. LinkedHashMap keeps the form's order.
    public static Map<String, String> validate(StudentForm form) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (form.name().isEmpty()) {
            errors.put("name", "Please enter your name.");
        } else if (!NAME.matcher(form.name()).matches() || form.name().chars().noneMatch(Character::isLetter)) {
            errors.put("name", "Use 2 to 60 letters. Spaces, dots, hyphens and apostrophes are allowed.");
        }

        if (form.email().isEmpty()) {
            errors.put("email", "Please enter your email.");
        } else if (form.email().length() > 100 || !EMAIL.matcher(form.email()).matches()) {
            errors.put("email", "Please enter a valid email, like name@example.com.");
        }

        if (form.course().isEmpty()) {
            errors.put("course", "Please choose a course.");
        } else if (!COURSES.contains(form.course())) {             // someone sent a value that isn't in the list
            errors.put("course", "Please choose a course from the list.");
        }

        if (form.phone().isEmpty()) {
            errors.put("phone", "Please enter your phone number.");
        } else if (!MOBILE.matcher(phoneDigits(form.phone())).matches()) {
            errors.put("phone", "Please enter a 10-digit mobile number starting with 6, 7, 8 or 9.");
        }
        return errors;
    }

    // "+91 98765-43210" -> "9876543210": the form the number is saved in
    public static String phoneDigits(String phone) {
        String digits = phone.replaceAll("[\\s-]", "");
        if (digits.startsWith("+91")) {
            digits = digits.substring(3);
        }
        return digits;
    }
}
