import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ObserverDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Channel channel = new Channel("Java Training");

        for (int i = 1; i <= 3; i++) {
            System.out.print("Subscriber " + i + ": ");
            channel.subscribe(new User(sc.nextLine().trim()));
        }

        System.out.print("New video title: ");
        channel.upload(sc.nextLine().trim());            // notifies all three
    }
}

interface Subscriber {                                   // the observer
    void update(String channelName, String videoTitle);
}

class User implements Subscriber {
    private final String name;

    User(String name) {
        this.name = name;
    }

    @Override
    public void update(String channelName, String videoTitle) {
        System.out.println(name + " notified: " + channelName + " uploaded \"" + videoTitle + "\"");
    }
}

class Channel {                                          // the subject being watched
    private final String name;
    private final List<Subscriber> subscribers = new ArrayList<>();

    Channel(String name) {
        this.name = name;
    }

    void subscribe(Subscriber subscriber) {
        subscribers.add(subscriber);
    }

    void unsubscribe(Subscriber subscriber) {
        subscribers.remove(subscriber);
    }

    void upload(String videoTitle) {
        for (Subscriber subscriber : subscribers) {
            subscriber.update(name, videoTitle);
        }
    }
}
