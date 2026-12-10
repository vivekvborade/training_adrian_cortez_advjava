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
        String[] tests = {"Madam", "Racecar", "Level", "Java"};
        for (String t : tests) {
            System.out.println(t + " -> " + (isPalindrome(t) ? "Palindrome" : "Not a palindrome"));
        }
    }
}