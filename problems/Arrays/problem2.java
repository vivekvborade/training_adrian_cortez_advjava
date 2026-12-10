public class MaxMin {
    public static void main(String[] args) {
        int[] nums = {12, 45, 7, 23, 56, 89, 34, 10, 67, 41};

        int max = nums[0];   // start from the first element, not 0
        int min = nums[0];
        for (int i = 1; i < nums.length; i++) {
            if (nums[i] > max) max = nums[i];
            if (nums[i] < min) min = nums[i];
        }

        System.out.println("Largest  = " + max);
        System.out.println("Smallest = " + min);
    }
}