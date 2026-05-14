package cn.itcast.backproject.module.pattern.singleton;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * 单例模式 - 配置管理器（双重检查锁 + 读写锁）
 * 企业场景：全局配置中心，启动时加载，运行时支持热更新
 *
 * 为什么用双重检查锁：
 *   - 第一次检查避免每次都进入同步块（性能）
 *   - synchronized 保证只有一个线程初始化
 *   - volatile 防止指令重排序导致拿到半初始化对象
 *
 * 为什么用读写锁：
 *   - 配置读多写少，读写锁允许并发读，提升吞吐
 */
public class ConfigManager {

    private static volatile ConfigManager instance;

    private final Map<String, String> configs = new HashMap<>();
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();

    private ConfigManager() {
        loadDefaults();
    }

    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    instance = new ConfigManager();
                }
            }
        }
        return instance;
    }

    private void loadDefaults() {
        configs.put("app.name", "BackProject");
        configs.put("app.version", "1.0.0");
        configs.put("db.pool.size", "20");
        configs.put("cache.ttl.seconds", "300");
        System.out.println("[ConfigManager] 默认配置加载完成，共 " + configs.size() + " 项");
    }

    public String get(String key) {
        rwLock.readLock().lock();
        try {
            return configs.getOrDefault(key, "");
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public String get(String key, String defaultValue) {
        rwLock.readLock().lock();
        try {
            return configs.getOrDefault(key, defaultValue);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    // 热更新：运行时刷新单个配置项
    public void refresh(String key, String value) {
        rwLock.writeLock().lock();
        try {
            String old = configs.put(key, value);
            System.out.println("[ConfigManager] 热更新: " + key + " = " + old + " -> " + value);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public int size() {
        rwLock.readLock().lock();
        try {
            return configs.size();
        } finally {
            rwLock.readLock().unlock();
        }
    }
}
