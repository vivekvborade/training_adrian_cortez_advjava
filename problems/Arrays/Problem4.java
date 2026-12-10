public class EvenOdd {
    public static void main(String[] args) {
        int[] nums = {12, 45, 7, 23, 56, 89, 34, 10, 67, 41};

        int even = 0, odd = 0;
        for (int n : nums) {
            if (n % 2 == 0) even++;
            else odd++;
        }

        System.out.println("Even count = " + even);
        System.out.println("Odd count  = " + odd);
    }
}