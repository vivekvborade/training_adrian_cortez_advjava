import java.util.Arrays;

public class Anagram {
    static boolean isAnagram(String a, String b) {
        // ignore spaces and case
        char[] x = a.replaceAll("\\s", "").toLowerCase().toCharArray();
        char[] y = b.replaceAll("\\s", "").toLowerCase().toCharArray();
        if (x.length != y.length) return false;
        Arrays.sort(x);
        Arrays.sort(y);
        return Arrays.equals(x, y);    // same letters, same counts
    }

    public static void main(String[] args) {
        System.out.println("Listen / Silent -> " + isAnagram("Listen", "Silent"));
        System.out.println("Dormitory / Dirty room -> " + isAnagram("Dormitory", "Dirty room"));
        System.out.println("Java / Lava -> " + isAnagram("Java", "Lava"));
    }
}