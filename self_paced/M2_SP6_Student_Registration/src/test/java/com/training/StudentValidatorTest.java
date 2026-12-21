package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StudentValidatorTest {
    private static final StudentForm GOOD = new StudentForm("Adrian Cortez", "adrian@example.com", "Advanced Java", "9876543210");

    @Test
    void aGoodFormHasNoErrors() {
        assertTrue(StudentValidator.validate(GOOD).isEmpty());
    }

    @Test
    void anEmptyFormHasAnErrorForEveryFieldInOrder() {
        Map<String, String> errors = StudentValidator.validate(new StudentForm(null, " ", "", null));

        assertEquals(List.of("name", "email", "course", "phone"), List.copyOf(errors.keySet()));
    }

    @Test
    void valuesAreTrimmedAndSpacesSquashed() {
        StudentForm form = new StudentForm("  Adrian   Cortez ", " a@b.co ", "Core Java", " 98765 43210 ");

        assertEquals("Adrian Cortez", form.name());
        assertEquals("a@b.co", form.email());
        assertTrue(StudentValidator.validate(form).isEmpty());
    }

    // field | value | should be accepted?
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "name  | Zoë O'Brien-Smith    | true",
            "name  | A                    | false",
            "name  | Adrian2               | false",
            "name  | <script>             | false",
            "name  | ' - .'               | false",
            "email | first.last+java@mail.co.in | true",
            "email | adrian@                     | false",
            "email | adrian@example              | false",
            "email | two@@example.com            | false",
            "course | Spring Boot         | true",
            "course | Hacking 101         | false",
            "phone | +91 98765-43210      | true",
            "phone | 6000000000           | true",
            "phone | 5876543210           | false",
            "phone | 987654321            | false",
            "phone | 98765432100          | false",
            "phone | 98765abcde           | false"})
    void checksEachField(String field, String value, boolean accepted) {
        StudentForm form = switch (field) {
            case "name" -> new StudentForm(value, GOOD.email(), GOOD.course(), GOOD.phone());
            case "email" -> new StudentForm(GOOD.name(), value, GOOD.course(), GOOD.phone());
            case "course" -> new StudentForm(GOOD.name(), GOOD.email(), value, GOOD.phone());
            default -> new StudentForm(GOOD.name(), GOOD.email(), GOOD.course(), value);
        };
        Map<String, String> errors = StudentValidator.validate(form);

        assertEquals(accepted, errors.isEmpty(), errors.toString());
        if (!accepted) {
            assertEquals(List.of(field), List.copyOf(errors.keySet()));   // only that field is reported
        }
    }

    @Test
    void phoneNumbersAreSavedAsTenDigits() {
        assertEquals("9876543210", StudentValidator.phoneDigits("+91 98765-43210"));
    }
}
