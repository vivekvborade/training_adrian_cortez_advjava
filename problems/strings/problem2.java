import java.util.Scanner;

public class ReverseString {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter some words: ");
        String text = sc.nextLine();       // nextLine reads the whole line, spaces included

        // String is immutable; StringBuilder is mutable and has reverse()
        String reversed = new StringBuilder(text).reverse().toString();

        System.out.println("Original = " + text);
        System.out.println("Reversed = " + reversed);
        sc.close();
    }
}