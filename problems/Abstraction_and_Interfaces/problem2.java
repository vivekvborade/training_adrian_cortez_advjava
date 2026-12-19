import java.util.*;

interface Playable {
    void play();
}

class Guitar implements Playable {
    @Override
    public void play() {
        System.out.println("Guitar: strumming the strings");
    }
}

class Piano implements Playable {
    @Override
    public void play() {
        System.out.println("Piano: pressing the keys");
    }
}

public class PlayableDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("Guitar, piano or quit? ");
            String choice = sc.nextLine().trim().toLowerCase();

            if (choice.equals("quit")) {
                break;
            }

            Playable p;
            if (choice.equals("guitar")) {
                p = new Guitar();
            } else if (choice.equals("piano")) {
                p = new Piano();
            } else {
                System.out.println("Please type guitar, piano or quit.");
                continue;
            }
            p.play();
        }
    }
}