package com.interview.cache;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdditionalLRUTest {

    @Test
    void testLinkedHashMapLRU() {
        LinkedHashMapLRU<String, String> cache = new LinkedHashMapLRU<>(2);

        cache.put("1", "A");
        cache.put("2", "B");
        assertEquals("A", cache.get("1")); // 1 变为最近使用

        cache.put("3", "C"); // 应该淘汰 2

        assertNull(cache.get("2")); // LinkedHashMap get 不存在返回 null，而不是抛异常
        assertEquals("A", cache.get("1"));
        assertEquals("C", cache.get("3"));
    }

    @Test
    void testConcurrentHashMapLRU() {
        ConcurrentHashMapLRU<String, String> cache = new ConcurrentHashMapLRU<>(2);

        cache.put("1", "A");
        cache.put("2", "B");
        assertEquals("A", cache.get("1")); // 1 变为最近使用

        cache.put("3", "C"); // 应该淘汰 2

        assertNull(cache.get("2"));
        assertEquals("A", cache.get("1"));
        assertEquals("C", cache.get("3"));
    }


}
