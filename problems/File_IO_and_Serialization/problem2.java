import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class FileStatsDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Path path = readPath(sc, "Text file to count: ");

        try {
            List<String> lines = Files.readAllLines(path);
            int words = 0;
            int characters = 0;

            for (String line : lines) {
                characters += line.length();             // includes spaces, not line breaks
                if (!line.isBlank()) {
                    words += line.trim().split("\\s+").length;
                }
            }

            System.out.println("Lines     : " + lines.size());
            System.out.println("Words     : " + words);
            System.out.println("Characters: " + characters);
        } catch (NoSuchFileException e) {
            System.out.println("File not found: " + path);
        } catch (IOException e) {
            System.out.println("File error: " + e);
        }
    }

    static Path readPath(Scanner sc, String prompt) {
        System.out.print(prompt);
        return Path.of(sc.nextLine().trim().replace("\"", ""));  // Windows "Copy as path" adds quotes
    }
}
