public class DefaultMethodDemo {
    public static void main(String[] args) {
        Playable[] instruments = { new Guitar(), new Piano() };
        for (Playable p : instruments) {
            p.play();
            p.stop();
        }
    }
}

interface Playable {
    void play();

    default void stop() {            // has a body; implementing classes get it for free
        System.out.println(getClass().getSimpleName() + ": stopped (default stop)");
    }
}

class Guitar implements Playable {
    @Override
    public void play() {
        System.out.println("Guitar: strumming chords");
    }
    // no stop() here, so Guitar uses the default
}

class Piano implements Playable {
    @Override
    public void play() {
        System.out.println("Piano: playing keys");
    }

    @Override
    public void stop() {             // Piano overrides the default
        System.out.println("Piano: lifting the sustain pedal and stopping");
    }
}

