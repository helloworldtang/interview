package com.interview.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 基于 LinkedHashMap 的 LRU 实现
 * 
 * 核心：
 * 1. 继承 LinkedHashMap
 * 2. 构造函数 accessOrder = true (访问顺序)
 * 3. 重写 removeEldestEntry
 * 4. 外部加锁保证线程安全 (因为 LinkedHashMap 本身非线程安全)
 */
public class LinkedHashMapLRU<K, V> extends LinkedHashMap<K, V> {
    
    private final int capacity;
    private final ReentrantLock lock = new ReentrantLock();

    public LinkedHashMapLRU(int capacity) {
        // initialCapacity, loadFactor, accessOrder (true for access-order)
        super(capacity, 0.75f, true);
        this.capacity = capacity;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;
    }

    // 覆盖 get 方法加锁
    // 注意：由于构造函数中 accessOrder=true，super.get(key) 内部会自动将节点移到链表尾部（最近使用位置）
    @Override
    public V get(Object key) {
        lock.lock();
        try {
            return super.get(key);
        } finally {
            lock.unlock();
        }
    }

    // 覆盖 put 方法加锁
    @Override
    public V put(K key, V value) {
        lock.lock();
        try {
            return super.put(key, value);
        } finally {
            lock.unlock();
        }
    }
    
    // 覆盖 size 方法加锁
    @Override
    public int size() {
        lock.lock();
        try {
            return super.size();
        } finally {
            lock.unlock();
        }
    }
}
