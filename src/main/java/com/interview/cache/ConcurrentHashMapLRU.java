package com.interview.cache;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 基于 ConcurrentHashMap 的 LRU 实现
 * 
 * 核心：
 * 1. 使用 ConcurrentHashMap 存储数据 (O(1) 读写)
 * 2. 使用自定义双向链表维护 LRU 顺序
 * 3. 使用锁保护链表操作 (因为链表更新必须是原子的)
 * 
 * 注意：虽然使用了 CHM，但为了维护严格的 LRU 顺序，
 * 每次 get/put 仍然需要获取锁来更新链表，所以并发度受限于链表锁。
 * (这也是为什么高性能缓存如 Caffeine 使用 RingBuffer/分段等技术来异步更新 LRU 状态)
 */
public class ConcurrentHashMapLRU<K, V> {
    
    private final int capacity;
    private final ConcurrentHashMap<K, Node<K, V>> map;
    private final Node<K, V> head;
    private final Node<K, V> tail;
    private final ReentrantLock lock = new ReentrantLock();

    public ConcurrentHashMapLRU(int capacity) {
        this.capacity = capacity;
        this.map = new ConcurrentHashMap<>(capacity);
        this.head = new Node<>(null, null);
        this.tail = new Node<>(null, null);
        head.next = tail;
        tail.prev = head;
    }

    public V get(K key) {
        // CHM 读很快，但为了 LRU，我们必须更新链表
        Node<K, V> node = map.get(key);
        if (node == null) {
            return null;
        }
        
        // 只有更新链表位置需要加锁
        moveToHeadWithLock(node);
        return node.value;
    }

    public void put(K key, V value) {
        Node<K, V> newNode = new Node<>(key, value);
        
        // 尝试在锁外做一些事？很难，因为 put 涉及“如果存在则更新，如果不存在则插入”的复合操作
        // 简单起见，我们对核心逻辑加锁。
        // 优化点：利用 CHM 的 compute，但链表操作还是要锁。
        
        lock.lock();
        try {
            Node<K, V> oldNode = map.get(key);
            if (oldNode != null) {
                oldNode.value = value;
                moveToHead(oldNode);
            } else {
                map.put(key, newNode);
                addToHead(newNode);
                
                if (map.size() > capacity) {
                    removeLRU();
                }
            }
        } finally {
            lock.unlock();
        }
    }

    private void moveToHeadWithLock(Node<K, V> node) {
        lock.lock();
        try {
            // 双重检查，防止在等待锁时节点被移除
            if (map.containsKey(node.key)) {
                moveToHead(node);
            }
        } finally {
            lock.unlock();
        }
    }

    // --- 以下方法必须在锁内调用 ---

    private void moveToHead(Node<K, V> node) {
        removeNode(node);
        addToHead(node);
    }

    private void addToHead(Node<K, V> node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node;
        head.next = node;
    }

    private void removeNode(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    private void removeLRU() {
        Node<K, V> lruNode = tail.prev;
        if (lruNode != head) {
            removeNode(lruNode);
            map.remove(lruNode.key);
        }
    }

    // 简单的 Node 定义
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
}
