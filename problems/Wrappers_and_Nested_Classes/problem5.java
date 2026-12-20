import java.util.ArrayList;
import java.util.List;

public class VarDemo {
    public static void main(String[] args) {
        var number = 25;                                 // int
        var name = "Adrian";                             // String
        var colors = new ArrayList<>(List.of("red", "green", "blue"));   // ArrayList<String>

        // an int has no getClass(), so the cast to Object boxes it into an Integer
        System.out.println(number + " -> " + ((Object) number).getClass().getSimpleName());
        System.out.println(name + " -> " + name.getClass().getSimpleName());
        System.out.println(colors + " -> " + colors.getClass().getSimpleName());

        // number = "hello";         // won't compile: number is an int for good
    }
}
