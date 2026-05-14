package cn.itcast.backproject.module.pattern.singleton;

/**
 * 单例模式测试
 *
 * 企业场景：全局配置中心
 *   - 多线程并发读取配置
 *   - 运行时热更新单个配置项
 *
 * 核心价值：
 *   整个 JVM 进程只有一个 ConfigManager 实例，
 *   避免重复加载配置文件，保证配置一致性
 */
public class SingletonTest {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 单例模式测试（配置管理器）===\n");

        ConfigManager cm = ConfigManager.getInstance();
        System.out.println("配置项数量: " + cm.size());
        System.out.println("app.name = " + cm.get("app.name"));
        System.out.println("db.pool.size = " + cm.get("db.pool.size"));
        System.out.println("不存在的key = '" + cm.get("not.exist", "default_val") + "'");

        System.out.println("\n--- 验证单例：两次 getInstance() 是同一对象 ---");
        ConfigManager cm2 = ConfigManager.getInstance();
        System.out.println("cm == cm2: " + (cm == cm2));

        System.out.println("\n--- 热更新配置 ---");
        cm.refresh("db.pool.size", "50");
        System.out.println("更新后 db.pool.size = " + cm.get("db.pool.size"));

        System.out.println("\n--- 多线程并发读取 ---");
        Thread[] threads = new Thread[5];
        for (int i = 0; i < threads.length; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> {
                ConfigManager instance = ConfigManager.getInstance();
                System.out.println("  线程" + idx + " 读取 app.version = " + instance.get("app.version")
                        + "，hashCode=" + System.identityHashCode(instance));
            }, "config-reader-" + i);
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        System.out.println("\n=== 单例模式测试完成 ===");
    }
}
