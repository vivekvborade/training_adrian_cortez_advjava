public class VowelCount {
    public static void main(String[] args) {
        String text = "Hello Java World!";

        int vowels = 0, consonants = 0;
        for (char c : text.toLowerCase().toCharArray()) {
            if (c >= 'a' && c <= 'z') {              // letters only: skip spaces, digits, punctuation
                if ("aeiou".indexOf(c) != -1) vowels++;
                else consonants++;
            }
        }

        System.out.println("Text       = " + text);
        System.out.println("Vowels     = " + vowels);
        System.out.println("Consonants = " + consonants);
    }
}