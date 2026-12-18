package com.training.app;

import com.training.model.Greeter;           // the class from the other package
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter your name: ");
        String name = sc.nextLine().trim();
        int age = readInt(sc, "Enter your age: ");
        int years = readInt(sc, "How many years ahead? ");

        Greeter g = new Greeter(name);       // calling the class in com.training.model
        System.out.println(g.greet());
        System.out.println("In " + years + " years you will be " + g.ageInYears(age, years) + ".");
        sc.close();
    }

    // asks again until the user types a whole number that is 0 or more
    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int value = Integer.parseInt(sc.nextLine().trim());
                if (value >= 0) return value;
                System.out.println("It can't be negative.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}