package cn.itcast.backproject.module.pattern.decorator;

import java.util.HashMap;
import java.util.Map;

/**
 * 装饰器模式 - 缓存装饰器
 * 企业场景：在不修改 DbDataService 的前提下，透明地叠加本地缓存能力
 *
 * 装饰器 vs 继承：
 *   - 继承在编译期固定行为，无法动态组合
 *   - 装饰器在运行时按需叠加，CacheDecorator + LogDecorator 可任意组合顺序
 */
public class CacheDecorator implements DataService {

    private final DataService delegate;
    private final Map<String, String> cache = new HashMap<>();

    public CacheDecorator(DataService delegate) {
        this.delegate = delegate;
    }

    @Override
    public String query(String key) {
        if (cache.containsKey(key)) {
            System.out.println("  [CacheDecorator] 命中缓存 key=" + key);
            return cache.get(key);
        }
        System.out.println("  [CacheDecorator] 缓存未命中，穿透到下层 key=" + key);
        String value = delegate.query(key);
        cache.put(key, value);
        return value;
    }
}
