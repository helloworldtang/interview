package com.interview.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 题目2：LRU缓存 (面试标准版)
 * 要求：支持并发，不能使用ConcurrentHashMap、LinkedHashmap。
 * 
 * 实现：HashMap + 双向链表 + 全局锁 (ReentrantLock)
 * 这种实现简单清晰，完全满足线程安全要求。
 */
public class LRUCache<K, V> {
    
    // 双向链表节点
    private static class Node<K, V> {
        K key;
        V value;
        Node<K, V> prev;
        Node<K, V> next;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<K, Node<K, V>> map;
    
    // 伪头节点和伪尾节点，简化链表操作
    private final Node<K, V> head;
    private final Node<K, V> tail;
    
    // 全局锁，保证线程安全
    private final ReentrantLock lock = new ReentrantLock();

    public LRUCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
        this.map = new HashMap<>(capacity);
        
        // 初始化双向链表
        this.head = new Node<>(null, null);
        this.tail = new Node<>(null, null);
        head.next = tail;
        tail.prev = head;
    }

    /**
     * 获取值
     * 1. 加锁
     * 2. 从 Map 获取节点
     * 3. 如果存在，移动到链表头部（表示最近使用）
     * 4. 解锁
     */
    public V get(K key) {
        lock.lock();
        try {
            Node<K, V> node = map.get(key);
            if (node == null) {
                throw new RuntimeException("Key not found: " + key);
            }
            moveToHead(node);
            return node.value;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 插入或更新
     * 1. 加锁
     * 2. 检查 Key 是否存在
     * 3. 存在 -> 更新值，移动到头部
     * 4. 不存在 -> 创建新节点，加入 Map 和链表头部
     * 5. 检查容量 -> 超过则移除尾部节点（最近最少使用）
     * 6. 解锁
     */
    public void put(K key, V value) {
        lock.lock();
        try {
            Node<K, V> node = map.get(key);
            
            if (node != null) {
                // 更新值并移动到头部
                node.value = value;
                moveToHead(node);
            } else {
                // 新增节点
                Node<K, V> newNode = new Node<>(key, value);
                map.put(key, newNode);
                addToHead(newNode);

                // 超过容量，移除最近最少使用（尾部的前一个）
                if (map.size() > capacity) {
                    removeLRU();
                }
            }
        } finally {
            lock.unlock();
        }
    }
    
    // --- 链表辅助方法 (必须在锁内调用) ---
    private void moveToHead(Node<K, V> node) {
        removeNode(node);
        addToHead(node);
    }

    // 插入到头节点之后
    private void addToHead(Node<K, V> node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node;
        head.next = node;
    }

    // 从链表中移除节点
    private void removeNode(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    // 移除最近最少使用的节点（Tail 的前一个）
    private void removeLRU() {
        Node<K, V> lruNode = tail.prev;
        if (lruNode != head) {
            removeNode(lruNode);
            map.remove(lruNode.key);
        }
    }

    // 仅用于测试
    public int size() {
        lock.lock();
        try {
            return map.size();
        } finally {
            lock.unlock();
        }
    }
}
