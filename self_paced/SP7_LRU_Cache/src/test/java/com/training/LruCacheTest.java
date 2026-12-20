package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LruCacheTest {
    private LruCache<String, Integer> cache;

    @BeforeEach
    void makeFullCache() {           // runs before every test, so each one starts fresh
        cache = new LruCache<>(3);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
    }

    @Test
    void getReturnsTheStoredValue() {
        assertEquals(Optional.of(2), cache.get("b"));
    }

    @Test
    void getReturnsEmptyForAMissingKey() {
        assertEquals(Optional.empty(), cache.get("z"));
    }

    // ---------- eviction order ----------

    @Test
    void addingToAFullCacheRemovesTheOldestKey() {
        cache.put("d", 4);

        assertEquals(Optional.empty(), cache.get("a"));
        assertEquals(Optional.of(2), cache.get("b"));
        assertEquals(Optional.of(3), cache.get("c"));
        assertEquals(Optional.of(4), cache.get("d"));
    }

    @Test
    void getProtectsAKeyFromBeingRemoved() {
        cache.get("a");              // now "b" is the least recently used
        cache.put("d", 4);

        assertEquals(Optional.of(1), cache.get("a"));
        assertEquals(Optional.empty(), cache.get("b"));
    }

    @Test
    void updatingAKeyProtectsItFromBeingRemoved() {
        cache.put("a", 100);
        cache.put("d", 4);

        assertEquals(Optional.of(100), cache.get("a"));
        assertEquals(Optional.empty(), cache.get("b"));
    }

    @Test
    void keysAreRemovedInLeastRecentlyUsedOrder() {
        cache.get("b");
        cache.get("a");              // order is now c, b, a

        cache.put("d", 4);
        assertEquals("{b=2, a=1, d=4}", cache.toString());
        cache.put("e", 5);
        assertEquals("{a=1, d=4, e=5}", cache.toString());
    }

    // ---------- size, clear and capacity ----------

    @Test
    void sizeNeverGoesAboveTheCapacity() {
        for (int i = 0; i < 100; i++) {
            cache.put("key" + i, i);
        }
        assertEquals(3, cache.size());
    }

    @Test
    void updatingAKeyDoesNotChangeTheSize() {
        cache.put("a", 100);
        assertEquals(3, cache.size());
    }

    @Test
    void clearEmptiesTheCache() {
        cache.clear();

        assertEquals(0, cache.size());
        assertEquals(Optional.empty(), cache.get("a"));
    }

    @Test
    void capacityOneKeepsOnlyTheNewestKey() {
        LruCache<String, Integer> tiny = new LruCache<>(1);
        tiny.put("a", 1);
        tiny.put("b", 2);

        assertEquals(1, tiny.size());
        assertEquals(Optional.empty(), tiny.get("a"));
        assertEquals(Optional.of(2), tiny.get("b"));
    }

    @Test
    void capacityBelowOneIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LruCache<String, Integer>(0));
    }

    // ---------- nulls ----------

    @Test
    void nullKeysAreRejected() {
        assertThrows(NullPointerException.class, () -> cache.put(null, 1));
        assertThrows(NullPointerException.class, () -> cache.get(null));
        assertEquals(3, cache.size());                   // nothing was added or removed
    }

    @Test
    void nullValuesAreRejected() {
        assertThrows(NullPointerException.class, () -> cache.put("a", null));
        assertEquals(Optional.of(1), cache.get("a"));    // the old value is still there
    }
}
