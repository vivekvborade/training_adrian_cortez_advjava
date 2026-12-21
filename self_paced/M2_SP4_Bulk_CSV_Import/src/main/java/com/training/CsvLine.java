package com.training;

import java.util.ArrayList;
import java.util.List;

// Splits one CSV line into fields. Handles the usual CSV rules:
//   a,b,c            -> [a, b, c]
//   "Cable, USB-C",5 -> [Cable, USB-C, 5]          (commas inside quotes)
//   "He said ""hi""" -> [He said "hi"]             (a doubled quote is one quote)
public final class CsvLine {
    private CsvLine() {
    }

    public static List<String> split(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');                   // "" inside quotes
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("a quote is opened but never closed");
        }
        fields.add(field.toString());
        return fields;
    }

    // the opposite: quotes a field only when it needs it
    public static String quote(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
