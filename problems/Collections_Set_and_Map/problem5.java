import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

public class FirstNonRepeatingDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter some text: ");
        String text = sc.nextLine();

        Character result = firstNonRepeating(text);
        if (result == null) {
            System.out.println("No non-repeating character found.");
        } else {
            System.out.println("First non-repeating character: " + result);
        }
    }

    static Character firstNonRepeating(String text) {
        Map<Character, Integer> counts = new LinkedHashMap<>();   // remembers insertion order
        for (char c : text.toCharArray()) {
            counts.put(c, counts.getOrDefault(c, 0) + 1);
        }

        for (Map.Entry<Character, Integer> entry : counts.entrySet()) {
            if (entry.getValue() == 1) {
                return entry.getKey();                   // the first one with a count of 1
            }
        }
        return null;                                     // nothing appears exactly once
    }
}
