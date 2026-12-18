import java.util.*;

public class Anagram {
    static boolean isAnagram(String a, String b) {
        // ignore spaces and case
        char[] x = a.replaceAll("\\s", "").toLowerCase().toCharArray();
        char[] y = b.replaceAll("\\s", "").toLowerCase().toCharArray();
        if (x.length != y.length) return false;
        Arrays.sort(x);
        Arrays.sort(y);
        return Arrays.equals(x, y);    // same letters, same counts
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("Enter the first word or phrase (or type exit to quit): ");
            String first = sc.nextLine();
            if (first.trim().equalsIgnoreCase("exit")) break;

            System.out.print("Enter the second word or phrase: ");
            String second = sc.nextLine();

            String result = isAnagram(first, second) ? "are anagrams" : "are NOT anagrams";
            System.out.println("\"" + first + "\" and \"" + second + "\" " + result);
            System.out.println();
        }

        System.out.println("Goodbye!");
        sc.close();
    }
}