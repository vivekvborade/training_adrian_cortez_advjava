import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.TreeMap;

// The menu: asks the questions, calls the Library and shows any errors.
public class LibrarySystem {
    private static final Path BOOKS_FILE = Path.of("library_books.csv");
    private static final Path MEMBERS_FILE = Path.of("library_members.csv");

    private final Scanner sc = new Scanner(System.in);
    private final Library library = new Library();

    public static void main(String[] args) {
        new LibrarySystem().run();
    }

    void run() {
        System.out.println("LIBRARY MANAGEMENT");
        try {
            CsvStore.load(library, BOOKS_FILE, MEMBERS_FILE);
            System.out.println("Loaded " + library.allBooks().size() + " books and "
                    + library.allMembers().size() + " members.");
        } catch (IOException | LibraryException e) {
            // stop here, so that saving later can't replace a file we couldn't read
            System.out.println("Could not load the saved files: " + e.getMessage());
            return;
        }

        try {
            while (true) {
                System.out.println();
                System.out.println("1) Add book     2) Add member   3) Issue book   4) Return book");
                System.out.println("5) Search       6) List all     7) Mark lost    8) Save and exit");
                String choice = readLine("Choose an option: ");
                try {
                    if (choice.equals("8")) {
                        CsvStore.save(library, BOOKS_FILE, MEMBERS_FILE);
                        System.out.println("Saved. Goodbye!");
                        return;
                    }
                    handle(choice);
                } catch (LibraryException e) {
                    System.out.println("Error: " + e.getMessage());
                } catch (IOException e) {
                    System.out.println("Could not save: " + e);
                }
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println();
            System.out.println("Input closed. Changes were not saved.");
        }
    }

    private void handle(String choice) throws LibraryException {
        switch (choice) {
            case "1" -> System.out.println("Added " + library.addBook(readText("Title: "), readText("Author: ")));
            case "2" -> System.out.println("Added " + library.addMember(readText("Member name: ")));
            case "3" -> {
                Book book = library.issue(readNumber("Book id: "), readNumber("Member id: "),
                        readDate("Issue date"));
                System.out.println("Issued. Due back on " + book.dueDate() + ".");
            }
            case "4" -> {
                long fine = library.returnBook(readNumber("Book id: "), readDate("Return date"));
                System.out.println(fine == 0 ? "Returned on time. No fine." : "Returned late. Fine: Rs " + fine);
            }
            case "5" -> printBooks(library.search(readText("Title or author contains: ")));
            case "6" -> {
                printBooks(library.allBooks());
                library.allMembers().forEach(System.out::println);
            }
            case "7" -> System.out.println("Updated " + library.markLost(readNumber("Book id: ")));
            default -> System.out.println("Please choose a number from 1 to 8.");
        }
    }

    private void printBooks(Collection<Book> books) {
        if (books.isEmpty()) {
            System.out.println("No books found.");
        }
        books.forEach(System.out::println);
    }

    // ---------- input: each method keeps asking until the answer is valid ----------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private String readText(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("Please type something.");
        }
    }

    private int readNumber(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private LocalDate readDate(String name) {
        while (true) {
            String text = readLine(name + " (YYYY-MM-DD, or Enter for today): ");
            if (text.isEmpty()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                System.out.println("Please enter a real date, like 2026-01-31.");
            }
        }
    }
}

enum BookStatus {
    AVAILABLE, ISSUED, LOST
}

record Member(int id, String name) {
    @Override
    public String toString() {
        return "Member #" + id + " " + name;
    }
}

// memberId and issuedOn are only used while the book is ISSUED; otherwise they are null.
// A record can't change, so issuing or returning a book makes a new Book.
record Book(int id, String title, String author, BookStatus status, Integer memberId, LocalDate issuedOn) {
    static final int LOAN_DAYS = 14;

    Book(int id, String title, String author) {
        this(id, title, author, BookStatus.AVAILABLE, null, null);
    }

    Book issuedTo(int newMemberId, LocalDate date) {
        return new Book(id, title, author, BookStatus.ISSUED, newMemberId, date);
    }

    Book withoutLoan(BookStatus newStatus) {
        return new Book(id, title, author, newStatus, null, null);
    }

    LocalDate dueDate() {
        return issuedOn.plusDays(LOAN_DAYS);
    }

    @Override
    public String toString() {
        String text = "Book #" + id + " \"" + title + "\" by " + author + " [" + status + "]";
        return status == BookStatus.ISSUED ? text + " to member #" + memberId + ", due " + dueDate() : text;
    }
}

// All the rules about books and members.
class Library {
    static final int FINE_PER_DAY = 5;

    private final Map<Integer, Book> books = new TreeMap<>();
    private final Map<Integer, Member> members = new TreeMap<>();

    Book addBook(String title, String author) {
        Book book = new Book(nextId(books), title, author);
        books.put(book.id(), book);
        return book;
    }

    Member addMember(String name) {
        Member member = new Member(nextId(members), name);
        members.put(member.id(), member);
        return member;
    }

    private static int nextId(Map<Integer, ?> map) {
        int id = 1;
        while (map.containsKey(id)) {
            id++;
        }
        return id;
    }

    Book issue(int bookId, int memberId, LocalDate date) throws LibraryException {
        Book book = findBook(bookId);
        if (!members.containsKey(memberId)) {
            throw new LibraryException("there is no member with id " + memberId);
        }
        if (book.status() != BookStatus.AVAILABLE) {
            throw new LibraryException("this book is " + book.status() + ", so it can't be issued");
        }
        Book issued = book.issuedTo(memberId, date);
        books.put(bookId, issued);
        return issued;
    }

    // returns the fine in rupees
    long returnBook(int bookId, LocalDate date) throws LibraryException {
        Book book = findBook(bookId);
        if (book.status() != BookStatus.ISSUED) {
            throw new LibraryException("this book is " + book.status() + ", so it can't be returned");
        }
        if (date.isBefore(book.issuedOn())) {
            throw new LibraryException("the return date is before the issue date, " + book.issuedOn());
        }
        books.put(bookId, book.withoutLoan(BookStatus.AVAILABLE));
        return calculateFine(book.issuedOn(), date);
    }

    static long calculateFine(LocalDate issuedOn, LocalDate returnedOn) {
        long daysKept = ChronoUnit.DAYS.between(issuedOn, returnedOn);
        long daysLate = Math.max(0, daysKept - Book.LOAN_DAYS);
        return daysLate * FINE_PER_DAY;
    }

    Book markLost(int bookId) throws LibraryException {
        Book lost = findBook(bookId).withoutLoan(BookStatus.LOST);
        books.put(bookId, lost);
        return lost;
    }

    List<Book> search(String text) {
        String wanted = text.toLowerCase();
        return books.values().stream()
                .filter(b -> b.title().toLowerCase().contains(wanted)
                        || b.author().toLowerCase().contains(wanted))
                .toList();
    }

    private Book findBook(int id) throws LibraryException {
        Book book = books.get(id);
        if (book == null) {
            throw new LibraryException("there is no book with id " + id);
        }
        return book;
    }

    Collection<Book> allBooks() {
        return books.values();
    }

    Collection<Member> allMembers() {
        return members.values();
    }

    // used when loading: these keep the ids from the file
    void restore(Member member) throws LibraryException {
        if (members.putIfAbsent(member.id(), member) != null) {
            throw new LibraryException("member id " + member.id() + " is used twice");
        }
    }

    void restore(Book book) throws LibraryException {
        if (book.status() == BookStatus.ISSUED && !members.containsKey(book.memberId())) {
            throw new LibraryException("it is issued to unknown member " + book.memberId());
        }
        if (books.putIfAbsent(book.id(), book) != null) {
            throw new LibraryException("book id " + book.id() + " is used twice");
        }
    }
}

// Saves the library to two CSV files, and loads it again.
final class CsvStore {
    private CsvStore() {
    }

    static void save(Library library, Path booksFile, Path membersFile) throws IOException {
        List<String> memberLines = new ArrayList<>();
        memberLines.add("id,name");
        for (Member m : library.allMembers()) {
            memberLines.add(toLine(m.id(), m.name()));
        }

        List<String> bookLines = new ArrayList<>();
        bookLines.add("id,title,author,status,memberId,issuedOn");
        for (Book b : library.allBooks()) {
            bookLines.add(toLine(b.id(), b.title(), b.author(), b.status(), b.memberId(), b.issuedOn()));
        }

        Files.write(membersFile, memberLines);
        Files.write(booksFile, bookLines);
    }

    static void load(Library library, Path booksFile, Path membersFile) throws IOException, LibraryException {
        // members first, because an issued book needs its member to exist
        for (List<String> f : readRows(membersFile, 2)) {
            try {
                library.restore(new Member(Integer.parseInt(f.get(0)), f.get(1)));
            } catch (RuntimeException | LibraryException e) {
                throw new LibraryException("bad row " + f + " in " + membersFile + ": " + e.getMessage());
            }
        }
        for (List<String> f : readRows(booksFile, 6)) {
            try {
                Book book = new Book(Integer.parseInt(f.get(0)), f.get(1), f.get(2));
                BookStatus status = BookStatus.valueOf(f.get(3));
                library.restore(status == BookStatus.ISSUED
                        ? book.issuedTo(Integer.parseInt(f.get(4)), LocalDate.parse(f.get(5)))
                        : book.withoutLoan(status));
            } catch (RuntimeException | LibraryException e) {        // bad number, date or status
                throw new LibraryException("bad row " + f + " in " + booksFile + ": " + e.getMessage());
            }
        }
    }

    private static List<List<String>> readRows(Path file, int columns) throws IOException, LibraryException {
        List<List<String>> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            return rows;             // first run: nothing has been saved yet
        }
        List<String> lines = Files.readAllLines(file);
        for (int i = 1; i < lines.size(); i++) {         // line 0 is the header
            if (lines.get(i).isBlank()) {
                continue;
            }
            List<String> fields = parseLine(lines.get(i));
            if (fields.size() != columns) {
                throw new LibraryException(file + " line " + (i + 1) + " should have " + columns + " columns");
            }
            rows.add(fields);
        }
        return rows;
    }

    private static String toLine(Object... values) {
        List<String> fields = new ArrayList<>();
        for (Object value : values) {
            String text = value == null ? "" : value.toString();
            if (text.contains(",") || text.contains("\"")) {
                text = "\"" + text.replace("\"", "\"\"") + "\"";         // CSV rule: "" means one quote
            }
            fields.add(text);
        }
        return String.join(",", fields);
    }

    // split(",") would break a title like "Hello, World", so this keeps track of quotes
    static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' && inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                field.append('"');   // two quotes inside quotes mean one real quote
                i++;
            } else if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        fields.add(field.toString());
        return fields;
    }
}

class LibraryException extends Exception {
    LibraryException(String message) {
        super(message);
    }
}
