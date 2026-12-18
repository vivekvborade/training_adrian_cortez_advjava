import java.util.Scanner;

public class WordCount {
    static int countWords(String sentence) {
        String trimmed = sentence.trim();
        if (trimmed.isEmpty()) return 0;
        // \\s+ splits on one or more spaces/tabs, so double spaces don't create empty "words"
        return trimmed.split("\\s+").length;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("Enter a sentence (or type exit to quit): ");
            String sentence = sc.nextLine();   // nextLine keeps the spaces between words

            if (sentence.trim().equalsIgnoreCase("exit")) break;

            int count = countWords(sentence);
            System.out.println("\"" + sentence + "\" -> " + count + (count == 1 ? " word" : " words"));
        }

        System.out.println("Goodbye!");
        sc.close();
    }
}