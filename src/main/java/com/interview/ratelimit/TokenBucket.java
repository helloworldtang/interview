package com.interview.ratelimit;

import java.util.concurrent.atomic.AtomicReference;

/**
 * 题目1：令牌桶
 * 要求：初始化最大容量和每秒生成数量。
 * tryAcquire(int tokens) 支持并发，不使用额外线程维护。
 * 
 * 改进：使用 CAS (AtomicReference) 替代 synchronized，实现无锁高并发。
 */
public class TokenBucket {
    private final long maxCapacity;
    private final double ratePerMillisecond;
    
    // 使用 AtomicReference 原子更新状态，避免锁竞争
    private final AtomicReference<BucketState> state;

    // 内部不可变状态类
    private static class BucketState {
        final double currentTokens;
        final long lastRefillTimestamp;

        BucketState(double currentTokens, long lastRefillTimestamp) {
            this.currentTokens = currentTokens;
            this.lastRefillTimestamp = lastRefillTimestamp;
        }
    }

    /**
     * @param maxCapacity 最大容量
     * @param tokensPerSecond 每秒生成的令牌数量
     */
    public TokenBucket(long maxCapacity, long tokensPerSecond) {
        if (maxCapacity <= 0 || tokensPerSecond <= 0) {
            throw new IllegalArgumentException("Capacity and rate must be positive");
        }
        this.maxCapacity = maxCapacity;
        // 将每秒的速率转换为每毫秒的速率
        this.ratePerMillisecond = (double) tokensPerSecond / 1000.0;
        
        // 初始化状态
        this.state = new AtomicReference<>(new BucketState(maxCapacity, System.currentTimeMillis()));
    }

    /**
     * 尝试获取令牌 (CAS 无锁实现)
     * @param tokens 需要获取的令牌数
     * @return 是否获取成功
     */
    public boolean tryAcquire(int tokens) {
        if (tokens <= 0) {
            return false;
        }

        while (true) {
            BucketState currentState = state.get();
            long now = System.currentTimeMillis();
            
            // 计算重填后的令牌数
            double newTokens = currentState.currentTokens;
            if (now > currentState.lastRefillTimestamp) {
                long timeElapsed = now - currentState.lastRefillTimestamp;
                double tokensToAdd = timeElapsed * ratePerMillisecond;
                newTokens = Math.min(maxCapacity, newTokens + tokensToAdd);
            } else {
                // 如果时间倒流或极短时间内调用，时间戳保持不变
                now = currentState.lastRefillTimestamp;
            }

            // 检查令牌是否足够
            if (newTokens < tokens) {
                return false;
            }

            // 构造新状态：扣减令牌，更新时间戳
            BucketState newState = new BucketState(newTokens - tokens, now);

            // CAS 更新，如果成功则返回 true，失败则循环重试
            if (state.compareAndSet(currentState, newState)) {
                return true;
            }
        }
    }

    // 仅用于测试观察
    public double getCurrentTokens() {
        BucketState currentState = state.get();
        long now = System.currentTimeMillis();
        if (now > currentState.lastRefillTimestamp) {
             long timeElapsed = now - currentState.lastRefillTimestamp;
             double tokensToAdd = timeElapsed * ratePerMillisecond;
             return Math.min(maxCapacity, currentState.currentTokens + tokensToAdd);
        }
        return currentState.currentTokens;
    }
}
