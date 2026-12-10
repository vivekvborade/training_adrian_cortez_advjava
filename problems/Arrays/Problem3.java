import java.util.Arrays;

public class ReverseArray {
    public static void main(String[] args) {
        int[] nums = {1, 2, 3, 4, 5, 6};
        System.out.println("Before: " + Arrays.toString(nums));

        int left = 0, right = nums.length - 1;
        while (left < right) {          // swap ends, move inward
            int temp = nums[left];
            nums[left] = nums[right];
            nums[right] = temp;
            left++;
            right--;
        }

        System.out.println("After:  " + Arrays.toString(nums));
    }
}