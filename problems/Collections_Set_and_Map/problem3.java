import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class FrequencyDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter some text: ");
        String text = sc.nextLine();

        Map<Character, Integer> counts = new HashMap<>();
        for (char c : text.toCharArray()) {
            counts.put(c, counts.getOrDefault(c, 0) + 1);    // 0 if c isn't in the map yet
        }

        for (Map.Entry<Character, Integer> entry : counts.entrySet()) {
            System.out.println("'" + entry.getKey() + "' = " + entry.getValue());
        }
    }
}
