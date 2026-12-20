package com.training;

public class Palindrome {
    // ignores capitals, spaces and punctuation
    public static boolean isPalindrome(String text) {
        String clean = text.toLowerCase().replaceAll("[^a-z0-9]", "");
        return clean.equals(new StringBuilder(clean).reverse().toString());
    }
}
