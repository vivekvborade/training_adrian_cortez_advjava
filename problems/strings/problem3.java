import java.util.Scanner;

public class Palindrome {
    static boolean isPalindrome(String s) {
        String lower = s.toLowerCase();
        int left = 0, right = lower.length() - 1;
        while (left < right) {
            if (lower.charAt(left) != lower.charAt(right)) return false;
            left++;
            right--;
        }
        return true;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("Enter a word (or type exit to quit): ");
            String word = sc.nextLine().trim();

            if (word.equalsIgnoreCase("exit")) break;     // stop the loop
            if (word.isEmpty()) continue;                 // ignore blank lines

            System.out.println(word + " -> " + (isPalindrome(word) ? "Palindrome" : "Not a palindrome"));
        }

        System.out.println("Goodbye!");
        sc.close();
    }
}