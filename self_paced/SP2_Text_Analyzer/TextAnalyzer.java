import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextAnalyzer {
    // letters or digits, with an apostrophe allowed inside a word (don't)
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:['’][\\p{L}\\p{N}]+)*");

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String text = readParagraph(sc);
        List<String> words = findWords(text);

        System.out.println("TEXT REPORT");
        System.out.println("-----------");
        System.out.println("Word count  : " + words.size());
        System.out.println("Longest word: " + longestWord(words));
        System.out.println("Palindromes : " + findPalindromes(words));

        int vowels = countVowels(text);
        int consonants = countEnglishLetters(text) - vowels;
        System.out.println("Vowels      : " + vowels);
        System.out.println("Consonants  : " + consonants);

        System.out.println();
        System.out.println("Word frequency:");
        wordFrequency(words).forEach((word, count) -> System.out.println("  " + word + " = " + count));

        System.out.println();
        System.out.println("Compressed  : " + compress(text));
    }

    // reads lines until an empty one, so a paragraph can have more than one line
    static String readParagraph(Scanner sc) {
        System.out.println("Enter a paragraph, then press Enter on an empty line to finish:");
        StringBuilder text = new StringBuilder();
        while (sc.hasNextLine()) {
            String line = sc.nextLine().trim();
            if (!line.isEmpty()) {
                if (!text.isEmpty()) {
                    text.append(' ');
                }
                text.append(line);
            } else if (!text.isEmpty()) {
                break;
            } else {
                System.out.println("Please type some text first.");
            }
        }
        return text.toString();
    }

    static List<String> findWords(String text) {
        List<String> words = new ArrayList<>();
        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            words.add(matcher.group());
        }
        return words;
    }

    // a TreeMap keeps its keys in alphabetical order
    static Map<String, Integer> wordFrequency(List<String> words) {
        Map<String, Integer> counts = new TreeMap<>();
        for (String word : words) {
            counts.merge(word.toLowerCase(), 1, Integer::sum);   // The and the count as one word
        }
        return counts;
    }

    // if several words have the same length, the first one wins
    static String longestWord(List<String> words) {
        String longest = "";
        for (String word : words) {
            if (word.length() > longest.length()) {
                longest = word;
            }
        }
        return longest.isEmpty() ? "(none)" : longest;
    }

    // a LinkedHashSet lists each palindrome once, in the order it appears
    static Set<String> findPalindromes(List<String> words) {
        Set<String> palindromes = new LinkedHashSet<>();
        for (String word : words) {
            String lower = word.toLowerCase();
            String reversed = new StringBuilder(lower).reverse().toString();
            if (lower.length() > 1 && lower.equals(reversed)) {  // skips "a" and "I"
                palindromes.add(lower);
            }
        }
        return palindromes;
    }

    static int countVowels(String text) {
        int count = 0;
        for (char c : text.toLowerCase().toCharArray()) {
            if ("aeiou".indexOf(c) >= 0) {
                count++;
            }
        }
        return count;
    }

    static int countEnglishLetters(String text) {
        int count = 0;
        for (char c : text.toLowerCase().toCharArray()) {
            if (c >= 'a' && c <= 'z') {
                count++;
            }
        }
        return count;
    }

    // aaabbc -> a3b2c1
    static String compress(String text) {
        StringBuilder result = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char current = text.charAt(i);
            int count = 0;
            while (i < text.length() && text.charAt(i) == current) {     // count this run
                count++;
                i++;
            }
            result.append(current).append(count);
        }
        return result.toString();
    }
}
