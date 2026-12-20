import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Scanner;

public class CopyDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Path source = readPath(sc, "Copy from: ");
        Path target = readPath(sc, "Copy to  : ");

        try {
            Files.copy(source, target);                  // won't overwrite an existing file
            System.out.println("Copied " + Files.size(target) + " bytes to " + target);
        } catch (NoSuchFileException e) {
            System.out.println("The file to copy, or the folder to copy it to, was not found.");
        } catch (FileAlreadyExistsException e) {
            System.out.println("Already exists: " + e.getFile());
        } catch (IOException e) {
            System.out.println("File error: " + e);
        }
    }

    static Path readPath(Scanner sc, String prompt) {
        System.out.print(prompt);
        return Path.of(sc.nextLine().trim().replace("\"", ""));  // Windows "Copy as path" adds quotes
    }
}
