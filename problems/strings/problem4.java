public class WordCount {
    static int countWords(String sentence) {
        String trimmed = sentence.trim();
        if (trimmed.isEmpty()) return 0;
        // \\s+ splits on one or more spaces/tabs, so double spaces don't create empty "words"
        return trimmed.split("\\s+").length;
    }

    public static void main(String[] args) {
        String[] tests = {"Java is fun to learn", "  extra   spaces   here  ", ""};
        for (String t : tests) {
            System.out.println("\"" + t + "\" -> " + countWords(t) + " words");
        }
    }
}