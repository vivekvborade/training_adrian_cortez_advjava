import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WordCountDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        List<String> texts = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            System.out.print("Sentence " + i + ": ");
            texts.add(sc.nextLine());
        }

        Map<String, Integer> counts = new ConcurrentHashMap<>();     // safe to share
        try (ExecutorService pool = Executors.newFixedThreadPool(3)) {
            for (String text : texts) {
                pool.submit(() -> countWords(text, counts));
            }
        }                            // waits here until all three tasks have finished

        counts.forEach((word, count) -> System.out.println(word + " = " + count));
    }

    static void countWords(String text, Map<String, Integer> counts) {
        for (String word : text.toLowerCase().split("\\W+")) {       // splits on anything but letters/digits
            if (!word.isEmpty()) {
                counts.merge(word, 1, Integer::sum);     // adds 1 in a single safe step
            }
        }
    }
}
