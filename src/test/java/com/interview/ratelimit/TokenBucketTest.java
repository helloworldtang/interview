package com.interview.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBucketTest {

    @Test
    void testBasicFlow() throws InterruptedException {
        // 容量 10，每秒 1000 个令牌（即每毫秒 1 个）
        long capacity = 10;
        long tokensPerSecond = 1000;

        TokenBucket bucket = new TokenBucket(capacity, tokensPerSecond);

        // 初始应该是满的
        assertTrue(bucket.tryAcquire(10));

        // 此时应该空了
        assertFalse(bucket.tryAcquire(1));

        // 等待 10 毫秒，应该能恢复约 10 个令牌
        Thread.sleep(10);
        assertTrue(bucket.tryAcquire(1));
    }

    @Test
    void testConcurrency() throws InterruptedException {
        int threadCount = 10;
        int requestsPerThread = 100;
        long capacity = 2000; // 足够大以处理所有并发请求
        long tokensPerSecond = 100000; // refill fast enough

        TokenBucket bucket = new TokenBucket(capacity, tokensPerSecond);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < requestsPerThread; j++) {
                        if (bucket.tryAcquire(1)) {
                            successCount.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertEquals(threadCount * requestsPerThread, successCount.get(), "Should handle all concurrent requests successfully if capacity is sufficient");
    }

    @Test
    void testRateLimiting() throws InterruptedException {
        // 容量 5，每秒 1 个（每毫秒 0.001 个）
        // 这样即使过了一点点时间，也不会产生足够的新令牌
        TokenBucket bucket = new TokenBucket(5, 1);

        assertTrue(bucket.tryAcquire(5)); // 消耗光
        assertFalse(bucket.tryAcquire(1)); // 应该失败
    }

    @Test
    void testCapacityLimit() throws InterruptedException {
        long capacity = 10;
        long tokensPerSecond = 100000; // 快速生成，每秒 10万 -> 每毫秒 100 个

        TokenBucket bucket = new TokenBucket(capacity, tokensPerSecond);

        // 1. 先消耗 5 个，剩 5 个
        assertTrue(bucket.tryAcquire(5));

        // 2. 等待 10ms，理论上会生成 1000 个令牌
        // 但桶容量只有 10，所以最多只能回到 10
        Thread.sleep(10);

        // 3. 尝试获取 11 个，应该失败（证明没有超过容量）
        assertFalse(bucket.tryAcquire(11));

        // 4. 获取 10 个应该成功
        assertTrue(bucket.tryAcquire(10));
    }


}
