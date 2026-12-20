import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;

public class SingletonDemo {
    public static void main(String[] args) throws InterruptedException {
        Scanner sc = new Scanner(System.in);
        System.out.print("Application name: ");
        ConfigManager.getInstance().set("app.name", sc.nextLine().trim());

        // two threads ask for the ConfigManager and get the same one
        Runnable task = () -> {
            ConfigManager config = ConfigManager.getInstance();
            System.out.println(Thread.currentThread().getName() + " reads: " + config.get("app.name"));
        };
        Thread t1 = new Thread(task, "Thread 1");
        Thread t2 = new Thread(task, "Thread 2");
        t1.start();
        t2.start();
        t1.join();
        t2.join();

        System.out.println("Same object? " + (ConfigManager.getInstance() == ConfigManager.getInstance()));
    }
}

final class ConfigManager {
    private final Map<String, String> settings = new ConcurrentHashMap<>();      // safe to share

    private ConfigManager() {        // private: nobody else can use "new"
        System.out.println("ConfigManager created");
    }

    // Java loads this class the first time getInstance() is called, and only ever once,
    // even if many threads call it at the same moment
    private static class Holder {
        private static final ConfigManager INSTANCE = new ConfigManager();
    }

    static ConfigManager getInstance() {
        return Holder.INSTANCE;
    }

    void set(String key, String value) {
        settings.put(key, value);
    }

    String get(String key) {
        return settings.get(key);
    }
}
