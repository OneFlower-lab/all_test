package cn.itcast.backproject.module.pattern.observer;

/**
 * 观察者模式 - 积分系统（观察者3）
 * 支付完成后按金额发放积分
 */
public class PointsObserver implements OrderObserver {

    private static final double POINTS_RATE = 10.0; // 每消费1元得10积分

    @Override
    public String getName() { return "PointsObserver"; }

    @Override
    public void onOrderEvent(OrderEvent event) {
        if (event.getStatus() == OrderEvent.Status.PAID) {
            long points = (long) (event.getAmount() * POINTS_RATE);
            System.out.println("  [积分系统] 订单 " + event.getOrderId()
                    + " 支付 ¥" + event.getAmount() + "，发放积分: " + points);
        }
    }
}
