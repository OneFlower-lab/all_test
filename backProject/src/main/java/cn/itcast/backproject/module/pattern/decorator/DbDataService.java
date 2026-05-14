package cn.itcast.backproject.module.pattern.decorator;

/**
 * 装饰器模式 - 核心数据库实现
 */
public class DbDataService implements DataService {

    @Override
    public String query(String key) {
        System.out.println("  [DbDataService] 查询数据库 key=" + key);
        // 模拟数据库查询耗时
        try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return "db_value_" + key;
    }
}
