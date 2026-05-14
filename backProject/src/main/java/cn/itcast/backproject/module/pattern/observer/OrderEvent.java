package cn.itcast.backproject.module.pattern.observer;

/**
 * 观察者模式 - 订单事件
 * 企业场景：电商订单状态变更，触发多个下游系统响应
 */
public class OrderEvent {

    public enum Status {
        CREATED,    // 订单创建
        PAID,       // 支付完成
        SHIPPED,    // 已发货
        CANCELLED   // 已取消
    }

    private final String orderId;
    private final Status status;
    private final double amount;

    public OrderEvent(String orderId, Status status, double amount) {
        this.orderId = orderId;
        this.status = status;
        this.amount = amount;
    }

    public String getOrderId() { return orderId; }
    public Status getStatus() { return status; }
    public double getAmount() { return amount; }

    @Override
    public String toString() {
        return "OrderEvent{orderId='" + orderId + "', status=" + status + ", amount=" + amount + "}";
    }
}
