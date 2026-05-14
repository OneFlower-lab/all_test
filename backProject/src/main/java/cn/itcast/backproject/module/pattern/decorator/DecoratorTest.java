package cn.itcast.backproject.module.pattern.decorator;

/**
 * 装饰器模式测试
 *
 * 企业场景：数据查询服务按需叠加缓存 + 日志
 *
 * 组合方式（洋葱模型，从外到内）：
 *   LogDecorator → CacheDecorator → DbDataService
 *
 * 核心价值：
 *   - 不修改 DbDataService 任何代码
 *   - 可以任意调整装饰器顺序和组合
 *   - 每个装饰器职责单一，易于测试
 */
public class DecoratorTest {

    public static void main(String[] args) {
        System.out.println("=== 装饰器模式测试（数据服务缓存+日志）===\n");

        // 组装：Log 包 Cache 包 Db
        DataService service = new LogDecorator(new CacheDecorator(new DbDataService()));

        System.out.println("--- 第1次查询 user:1001（缓存未命中，穿透到DB）---");
        service.query("user:1001");

        System.out.println("\n--- 第2次查询 user:1001（命中缓存）---");
        service.query("user:1001");

        System.out.println("\n--- 查询 user:1002（缓存未命中）---");
        service.query("user:1002");

        System.out.println("\n--- 只用日志装饰器（不加缓存）---");
        DataService logOnly = new LogDecorator(new DbDataService());
        logOnly.query("order:2001");
        logOnly.query("order:2001"); // 每次都打 DB

        System.out.println("\n=== 装饰器模式测试完成 ===");
    }
}
