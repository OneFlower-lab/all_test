package cn.itcast.backproject.module.pattern.observer;

/**
 * 观察者模式 - 通知系统（观察者2）
 * 各状态变更时向用户发送短信/推送
 */
public class NotificationObserver implements OrderObserver {

    @Override
    public String getName() { return "NotificationObserver"; }

    @Override
    public void onOrderEvent(OrderEvent event) {
        String msg;
        switch (event.getStatus()) {
            case CREATED:
                msg = "您的订单 " + event.getOrderId() + " 已创建，金额 ¥" + event.getAmount();
                break;
            case PAID:
                msg = "订单 " + event.getOrderId() + " 支付成功，正在备货";
                break;
            case SHIPPED:
                msg = "订单 " + event.getOrderId() + " 已发货，请注意查收";
                break;
            case CANCELLED:
                msg = "订单 " + event.getOrderId() + " 已取消，退款将在3个工作日内到账";
                break;
            default:
                msg = "订单状态更新: " + event.getStatus();
        }
        System.out.println("  [通知系统] 发送短信: " + msg);
    }
}
