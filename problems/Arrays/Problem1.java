public class SumAverage {
    public static void main(String[] args) {
        int[] nums = {12, 45, 7, 23, 56, 89, 34, 10, 67, 41};

        int sum = 0;
        for (int n : nums) {
            sum += n;
        }
        double average = (double) sum / nums.length;   // cast avoids integer division

        System.out.println("Sum     = " + sum);
        System.out.printf("Average = %.2f%n", average);
    }
}