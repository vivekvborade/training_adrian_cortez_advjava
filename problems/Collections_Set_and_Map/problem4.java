import java.util.Map;
import java.util.Scanner;
import java.util.TreeMap;

public class CapitalsDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Map<String, String> capitals = new TreeMap<>();  // keeps its keys sorted

        while (true) {
            System.out.print("Country (or done): ");
            String country = sc.nextLine().trim();
            if (country.equalsIgnoreCase("done")) {
                break;
            }
            System.out.print("Capital of " + country + ": ");
            capitals.put(country, sc.nextLine().trim());
        }

        System.out.println("Sorted by country:");
        for (Map.Entry<String, String> entry : capitals.entrySet()) {
            System.out.println(entry.getKey() + " -> " + entry.getValue());
        }
    }
}
