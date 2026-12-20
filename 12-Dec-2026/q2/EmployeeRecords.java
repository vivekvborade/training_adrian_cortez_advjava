import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Scanner;

public class EmployeeRecords {
    public static void main(String[] args) throws IOException {
        // This path is relative to the directory where the program is started.
        Path file = Path.of("java", "fileHandling", "Files", "employees.txt");
        String[] records = new String[2];
        Scanner scanner = new Scanner(System.in);

        // Collect both records before changing the file.
        for (int i = 0; i < records.length; i++) {
            System.out.println("Enter details for employee " + (i + 1) + ":");
            System.out.print("ID: ");
            String id = scanner.nextLine();
            System.out.print("Name: ");
            String name = scanner.nextLine();
            System.out.print("Job title: ");
            String jobTitle = scanner.nextLine();
            records[i] = "ID: " + id + ", Name: " + name + ", Job title: " + jobTitle;
        }

        // Create the parent folders if they do not already exist.
        Files.createDirectories(file.getParent());
        String existingContent = "";
        if (Files.exists(file)) {
            existingContent = Files.readString(file);
        }

        // CREATE makes the file if needed; APPEND keeps its existing contents.
        // The try-with-resources block closes the writer automatically.
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            // Start a new line if the existing file does not end with one.
            if (!existingContent.isEmpty() && !existingContent.endsWith("\n")
                    && !existingContent.endsWith("\r")) {
                writer.newLine();
            }
            for (String record : records) {
                writer.write(record);
                writer.newLine();
            }
        }

        System.out.println("Employee file contents:");
        System.out.print(Files.readString(file));
    }
}
