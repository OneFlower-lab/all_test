package cn.itcast.backproject.module.pattern.observer;

/**
 * 观察者模式测试
 *
 * 企业场景：电商订单状态机
 *   - 订单创建 → 支付 → 发货 → 取消
 *   - 库存系统、通知系统、积分系统各自独立订阅，互不耦合
 *
 * 核心价值：
 *   新增下游系统（如风控系统）只需 register 一个新 Observer，
 *   不需要修改订单核心代码，符合开闭原则
 */
public class ObserverTest {

    public static void main(String[] args) {
        System.out.println("=== 观察者模式测试（电商订单事件总线）===\n");

        OrderEventBus bus = new OrderEventBus();

        // 注册三个独立的下游系统
        bus.register(new InventoryObserver());
        bus.register(new NotificationObserver());
        bus.register(new PointsObserver());

        System.out.println();

        // 模拟订单生命周期
        String orderId = "ORD-20240514-001";

        bus.publish(new OrderEvent(orderId, OrderEvent.Status.CREATED, 299.0));
        bus.publish(new OrderEvent(orderId, OrderEvent.Status.PAID, 299.0));
        bus.publish(new OrderEvent(orderId, OrderEvent.Status.SHIPPED, 299.0));

        System.out.println("\n--- 模拟另一笔订单被取消 ---");
        String orderId2 = "ORD-20240514-002";
        bus.publish(new OrderEvent(orderId2, OrderEvent.Status.CREATED, 150.0));
        bus.publish(new OrderEvent(orderId2, OrderEvent.Status.CANCELLED, 150.0));

        System.out.println("\n--- 动态注销积分系统（如积分活动结束）---");
        PointsObserver points = new PointsObserver();
        bus.register(points);
        bus.unregister(points);
        bus.publish(new OrderEvent("ORD-20240514-003", OrderEvent.Status.PAID, 500.0));

        System.out.println("\n=== 观察者模式测试完成 ===");
    }
}
