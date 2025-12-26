# Java Interview Algorithms

本项目致力于收集和实现常见的 Java 后端面试算法题与系统设计场景题。
所有代码均采用标准 Java 实现，结构清晰，并包含完整的单元测试。

## 📁 项目结构与题目列表

代码按照功能场景进行分包管理：

### 1. 限流 (Rate Limiting)

**Package:** `com.interview.ratelimit`

- **令牌桶算法 (Token Bucket)**
  - 实现类：`TokenBucket.java`
  - **特点**：
    - 基于 CAS (`AtomicReference`) 的无锁实现，支持高并发。
    - 采用惰性计算 (Lazy Refill) 策略，无需后台线程。
    - 支持初始化容量和生成速率（每秒），严格遵守最大容量限制。

### 2. 缓存 (Cache)

**Package:** `com.interview.cache`

- **LRU 缓存 (Least Recently Used)**
  - **标准手写版** (`LRUCache.java`)：
    - 使用 `HashMap` + 自定义双向链表。
    - 配合 `ReentrantLock` 保证线程安全，代码逻辑清晰，适合面试手写。
  - **LinkedHashMap 版** (`LinkedHashMapLRU.java`)：
    - 继承 JDK 原生 `LinkedHashMap`。
    - 利用 `accessOrder=true` 特性自动维护访问顺序。
    - 外部加锁保证并发安全。
  - **ConcurrentHashMap 版** (`ConcurrentHashMapLRU.java`)：
    - 使用 `ConcurrentHashMap` 优化读性能。
    - 配合锁保护的双向链表维护严格的 LRU 顺序。

## 🚀 环境与运行

- **JDK**: 1.8+
- **Build Tool**: Maven

### 运行测试

```bash
mvn test
```

## 📄 License

MIT License
