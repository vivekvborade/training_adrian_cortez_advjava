import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Stream;

public class ListJavaFilesDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Path folder = readPath(sc, "Folder to search: ");

        // walk() keeps folders open, so the stream has to be closed
        try (Stream<Path> paths = Files.walk(folder)) {  // includes all subfolders
            List<Path> javaFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .toList();

            javaFiles.forEach(System.out::println);
            System.out.println("Found " + javaFiles.size() + " .java files");
        } catch (NoSuchFileException e) {
            System.out.println("Folder not found: " + folder);
        } catch (IOException e) {
            System.out.println("File error: " + e);
        }
    }

    static Path readPath(Scanner sc, String prompt) {
        System.out.print(prompt);
        return Path.of(sc.nextLine().trim().replace("\"", ""));  // Windows "Copy as path" adds quotes
    }
}
