package com.training;

// Helpers for writing HTML pages.
final class Html {
    private Html() {
    }

    // Turns characters that mean something in HTML into safe text. Without this, someone could
    // type <script> into the form and it would run in the browser (an XSS attack).
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static String page(String title, String body) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"><title>%s</title></head>
                <body>
                %s
                <p><a href="./">Back to the list</a></p>
                </body>
                </html>
                """.formatted(escape(title), body);
    }
}
