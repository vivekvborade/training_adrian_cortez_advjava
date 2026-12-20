package com.training;

import java.util.Scanner;

public class LruCacheDemo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        LruCache<String, String> cache = new LruCache<>(3);
        System.out.println("LRU cache that holds 3 items. The first one shown is the next to be removed.");
        System.out.println("Commands: put KEY VALUE, get KEY, size, clear, quit");

        while (true) {
            System.out.print("> ");
            if (!sc.hasNextLine()) {
                return;
            }
            String[] words = sc.nextLine().trim().split("\\s+", 3);      // the value can have spaces
            String command = words[0].toLowerCase();

            if (command.equals("put") && words.length == 3) {
                cache.put(words[1], words[2]);
            } else if (command.equals("get") && words.length == 2) {
                System.out.println(cache.get(words[1]).orElse("Not in the cache"));
            } else if (command.equals("size") && words.length == 1) {
                System.out.println(cache.size());
            } else if (command.equals("clear") && words.length == 1) {
                cache.clear();
            } else if (command.equals("quit")) {
                return;
            } else {
                System.out.println("Please type: put KEY VALUE, get KEY, size, clear or quit");
            }
            System.out.println("Cache: " + cache);
        }
    }
}
