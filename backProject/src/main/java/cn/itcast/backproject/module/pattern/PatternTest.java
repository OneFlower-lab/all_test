package cn.itcast.backproject.module.pattern;

/**
 * 设计模式模块测试类
 * 
 * 功能点：
 * 1. 责任链：三个节点（校验→策略路由→日志），请求 id≤0 时中断并返回失败
 * 2. 策略模式：根据 id 奇偶执行不同策略（偶数打印，奇数 sleep 5ms）
 * 3. 工厂模式：根据配置字符串（fast/safe）动态组装责任链顺序
 *    - safe 链额外增加重试节点
 * 4. 运行验证：连续发送20个请求，输出每个请求经过的节点名称和总耗时
 */
public class PatternTest {
    
    public static void main(String[] args) {
        System.out.println("=== 设计模式模块测试 ===");
        System.out.println("1. ChainOfResponsibilityTest - 责任链模式");
        System.out.println("2. StrategyTest - 策略模式");
        System.out.println("3. FactoryTest - 工厂模式（动态组装责任链）");
        System.out.println("4. IntegrationTest - 集成测试（20个请求）");
    }
}
