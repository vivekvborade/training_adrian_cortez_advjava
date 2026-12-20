import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Scanner;

public class FileStatistics {
    public static void main(String[] args) throws IOException {
        System.out.println("Enter file path:");
        Scanner scanner = new Scanner(System.in);
        String fileName = scanner.nextLine();

        String text = Files.readString(Paths.get(fileName));
        int characters = text.length();
        int words = 0;
        int lines = 0;
        boolean inWord = false;

        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            boolean whitespace = Character.isWhitespace(current);
            if (!whitespace && !inWord) {
                words++;
            }
            inWord = !whitespace;

            if (current == '\n') {
                lines++;
            }
        }

        if (!text.isEmpty() && text.charAt(text.length() - 1) != '\n') {
            lines++;
        }

        System.out.println("Total characters: " + characters);
        System.out.println("Total words: " + words);
        System.out.println("Total lines: " + lines);
    }
}
