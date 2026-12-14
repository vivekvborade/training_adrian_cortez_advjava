
public class PlayableDemo {
    public static void main(String[] args) {
        Playable[] instruments = { new Guitar(), new Piano() };
        for (Playable p : instruments) {
            p.play();
        }
    }
}

interface Playable {
    void play();                     // implicitly public and abstract
}

class Guitar implements Playable {
    @Override
    public void play() {             // must be public: interface methods are public
        System.out.println("Guitar: strumming chords");
    }
}

class Piano implements Playable {
    @Override
    public void play() {
        System.out.println("Piano: playing keys");
    }
}
