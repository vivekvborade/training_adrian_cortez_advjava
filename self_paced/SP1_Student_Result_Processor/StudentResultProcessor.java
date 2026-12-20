import java.util.Scanner;

public class StudentResultProcessor {
    static final int MAX_STUDENTS = 50;
    static final int MAX_MARK = 100;
    static final String[] SUBJECTS = { "Math", "Science", "English", "History", "Computer" };

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int count = readInt(sc, "How many students (1 to " + MAX_STUDENTS + ")? ", 1, MAX_STUDENTS);

        // names[i] and marks[i] belong to the same student
        String[] names = new String[count];
        int[][] marks = new int[count][SUBJECTS.length];         // one row per student

        for (int i = 0; i < count; i++) {
            System.out.println();
            names[i] = readName(sc, "Name of student " + (i + 1) + ": ");
            for (int s = 0; s < SUBJECTS.length; s++) {
                marks[i][s] = readInt(sc, "  " + SUBJECTS[s] + " (0 to " + MAX_MARK + "): ", 0, MAX_MARK);
            }
        }

        int[] totals = new int[count];
        for (int i = 0; i < count; i++) {
            totals[i] = total(marks[i]);
        }

        int[] order = sortByTotal(totals);
        printResultSheet(names, marks, totals, order);
        printTopper(names, totals, order);
        printSubjectAverages(marks);
    }

    // ---------- calculations ----------

    static int total(int[] studentMarks) {
        int sum = 0;
        for (int mark : studentMarks) {
            sum += mark;
        }
        return sum;
    }

    static double percentage(int total) {
        return total * 100.0 / (SUBJECTS.length * MAX_MARK);     // 100.0 avoids integer division
    }

    static char grade(double percentage) {
        if (percentage >= 85) return 'A';
        if (percentage >= 70) return 'B';
        if (percentage >= 55) return 'C';
        if (percentage >= 40) return 'D';
        return 'F';
    }

    // Returns the student positions from highest total to lowest. Only the positions are
    // sorted, so names and marks stay lined up. Insertion sort keeps ties in input order.
    static int[] sortByTotal(int[] totals) {
        int[] order = new int[totals.length];
        for (int i = 0; i < totals.length; i++) {
            int j = i;
            while (j > 0 && totals[order[j - 1]] < totals[i]) {
                order[j] = order[j - 1];                         // move the lower total down
                j--;
            }
            order[j] = i;
        }
        return order;
    }

    // ---------- output ----------

    static void printResultSheet(String[] names, int[][] marks, int[] totals, int[] order) {
        int nameWidth = 4;                                       // at least as wide as "Name"
        for (String name : names) {
            nameWidth = Math.max(nameWidth, name.length());
        }
        String nameFormat = "%-" + nameWidth + "s";

        StringBuilder header = new StringBuilder(String.format(nameFormat, "Name"));
        for (String subject : SUBJECTS) {
            header.append(String.format("%10s", subject));
        }
        header.append(String.format("%8s%9s%7s", "Total", "Percent", "Grade"));

        System.out.println();
        System.out.println("RESULT SHEET");
        System.out.println(header);
        System.out.println("-".repeat(header.length()));

        for (int i : order) {
            System.out.printf(nameFormat, names[i]);
            for (int mark : marks[i]) {
                System.out.printf("%10d", mark);
            }
            double percent = percentage(totals[i]);
            System.out.printf("%8d%8.2f%%%7s%n", totals[i], percent, grade(percent));
        }
    }

    // prints more than one name if students tie for first place
    static void printTopper(String[] names, int[] totals, int[] order) {
        int best = totals[order[0]];
        System.out.println();
        for (int i : order) {
            if (totals[i] == best) {
                System.out.printf("Class topper: %s (%d, %.2f%%)%n", names[i], best, percentage(best));
            }
        }
    }

    static void printSubjectAverages(int[][] marks) {
        System.out.println();
        System.out.println("Subject averages:");
        for (int s = 0; s < SUBJECTS.length; s++) {
            int sum = 0;
            for (int[] studentMarks : marks) {
                sum += studentMarks[s];                          // same column, every row
            }
            System.out.printf("  %-10s%6.2f%n", SUBJECTS[s], (double) sum / marks.length);
        }
    }

    // ---------- input: each method keeps asking until the answer is valid ----------

    static int readInt(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String text = sc.nextLine().trim();
            try {
                int number = Integer.parseInt(text);
                if (number >= min && number <= max) {
                    return number;
                }
                System.out.println("  Invalid: " + number + " is not between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  Invalid: \"" + text + "\" is not a whole number.");
            }
        }
    }

    static String readName(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String name = sc.nextLine().trim();
            if (!name.isEmpty()) {
                return name;
            }
            System.out.println("  Invalid: the name can't be empty.");
        }
    }
}
