import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class WriteReadDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Path path = readPath(sc, "New file name (like notes.txt): ");
        if (Files.exists(path)) {
            System.out.println("That file already exists: " + path);
            return;
        }

        List<String> lines = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            System.out.print("Line " + i + ": ");
            lines.add(sc.nextLine());
        }

        try {
            Files.write(path, lines, StandardOpenOption.CREATE_NEW);     // won't overwrite a file
            System.out.println("Saved to " + path.toAbsolutePath());

            System.out.println("Read back:");
            for (String line : Files.readAllLines(path)) {
                System.out.println("  " + line);
            }
        } catch (IOException e) {
            System.out.println("File error: " + e);
        }
    }

    static Path readPath(Scanner sc, String prompt) {
        System.out.print(prompt);
        return Path.of(sc.nextLine().trim().replace("\"", ""));  // Windows "Copy as path" adds quotes
    }
}
