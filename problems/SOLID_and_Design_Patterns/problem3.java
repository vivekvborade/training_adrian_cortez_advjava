import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class BuilderDemo {
    public static void main(String[] args) {
        // all in one chain, with only the options you want
        Pizza example = new Pizza.Builder("large").addTopping("ham").extraCheese().build();
        System.out.println("Example: " + example);

        Scanner sc = new Scanner(System.in);
        System.out.print("Size: ");
        Pizza.Builder builder = new Pizza.Builder(sc.nextLine().trim());

        while (true) {
            System.out.print("Add a topping (or done): ");
            String topping = sc.nextLine().trim();
            if (topping.equalsIgnoreCase("done")) {
                break;
            }
            builder.addTopping(topping);
        }

        System.out.print("Extra cheese? (yes/no): ");
        if (sc.nextLine().trim().equalsIgnoreCase("yes")) {
            builder.extraCheese();
        }

        Pizza pizza = builder.build();
        System.out.println("Yours  : " + pizza);
    }
}

class Pizza {
    private final String size;                           // required
    private final List<String> toppings;                 // optional
    private final boolean extraCheese;                   // optional

    private Pizza(Builder builder) {                     // only the Builder can make a Pizza
        this.size = builder.size;
        this.toppings = List.copyOf(builder.toppings);
        this.extraCheese = builder.extraCheese;
    }

    @Override
    public String toString() {
        return size + " pizza, toppings " + toppings + (extraCheese ? ", extra cheese" : "");
    }

    static class Builder {
        private final String size;
        private final List<String> toppings = new ArrayList<>();
        private boolean extraCheese = false;

        Builder(String size) {       // required values go in the constructor
            this.size = size;
        }

        Builder addTopping(String topping) {
            toppings.add(topping);
            return this;             // returning the builder is what allows chaining
        }

        Builder extraCheese() {
            extraCheese = true;
            return this;
        }

        Pizza build() {
            return new Pizza(this);
        }
    }
}
