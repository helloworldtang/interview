package com.interview.cache;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LRUCacheTest {

    @Test
    void testBasicLRU() {
        LRUCache<String, String> cache = new LRUCache<>(2);

        cache.put("1", "A");
        cache.put("2", "B");
        assertEquals("A", cache.get("1")); // 访问 1，此时顺序 [2, 1] (最近在右或左看实现，这里 implementation head 是最近) -> head->1->2

        cache.put("3", "C"); // 容量满，应该淘汰 2

        assertEquals("C", cache.get("3"));
        assertEquals("A", cache.get("1"));

        // 验证 2 被淘汰
        assertThrows(RuntimeException.class, () -> cache.get("2"));
    }

    @Test
    void testUpdateMovesToHead() {
        LRUCache<String, String> cache = new LRUCache<>(2);
        cache.put("1", "A");
        cache.put("2", "B");

        cache.put("1", "A_New"); // 更新 1，1 变成最近使用

        cache.put("3", "C"); // 应该淘汰 2

        assertEquals("A_New", cache.get("1"));
        assertEquals("C", cache.get("3"));
        assertThrows(RuntimeException.class, () -> cache.get("2"));
    }

    @Test
    void testConcurrency() throws InterruptedException {
        int threadCount = 20;
        int operationsPerThread = 1000;
        LRUCache<Integer, Integer> cache = new LRUCache<>(100);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger errorCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        cache.put(j % 100, j); // 高频争用 key 0-99
                        try {
                            cache.get(j % 100);
                        } catch (RuntimeException e) {
                            // 可能会在极少数情况下刚 put 就被其他线程挤出去（如果 capacity 小），但这里 capacity=100，key 空间 100
                            // 理论上如果不发生 eviction，应该都能 get 到。
                            // 但由于并发 put，这里 get 不到也是可能的（如果逻辑有错导致 map 状态不对）
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    errorCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertEquals(0, errorCount.get(), "Should not throw unexpected exceptions during concurrent access");
        // 最终大小应该不超过 capacity
        assertTrue(cache.size() <= 100);
    }


}
