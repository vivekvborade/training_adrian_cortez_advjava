import java.util.Scanner;

public class PairDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Name: ");
        String name = sc.nextLine().trim();
        int age = readInt(sc, "Age: ");

        Pair<String, Integer> person = new Pair<>(name, age);
        Pair<Integer, Boolean> check = new Pair<>(age, age >= 18);

        System.out.println("Name and age : " + person);
        System.out.println("Age and adult: " + check);

        int nextAge = person.getValue() + 1;             // no cast needed: it's an Integer
        System.out.println("Next birthday: " + nextAge);
    }

    // keeps asking until the user types a whole number
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}

class Pair<K, V> {                   // K and V are chosen when a Pair is created
    private K key;
    private V value;

    Pair(K key, V value) {
        this.key = key;
        this.value = value;
    }

    K getKey() {
        return key;
    }

    V getValue() {
        return value;
    }

    @Override
    public String toString() {
        return "(" + key + ", " + value + ")";
    }
}
