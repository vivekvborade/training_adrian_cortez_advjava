package com.training;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A cache with a fixed capacity. When it is full, adding a new key removes the least recently
 * used one. Both get and put count as using a key. Null keys and values are not allowed.
 * Not safe to share between threads.
 */
public class LruCache<K, V> {
    private final Map<K, V> map;

    public LruCache(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1, but was " + capacity);
        }
        // true = "access order": using a key moves it to the end, so the first key is always
        // the least recently used. 16 and 0.75f are LinkedHashMap's normal settings.
        this.map = new LinkedHashMap<>(16, 0.75f, true) {
            // LinkedHashMap asks this after every new key: should the first entry be removed?
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > capacity;
            }
        };
    }

    public void put(K key, V value) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");
        map.put(key, value);
    }

    public Optional<V> get(K key) {
        Objects.requireNonNull(key, "key must not be null");
        return Optional.ofNullable(map.get(key));        // empty if the key isn't in the cache
    }

    public int size() {
        return map.size();
    }

    public void clear() {
        map.clear();
    }

    // least recently used first
    @Override
    public String toString() {
        return map.toString();
    }
}
