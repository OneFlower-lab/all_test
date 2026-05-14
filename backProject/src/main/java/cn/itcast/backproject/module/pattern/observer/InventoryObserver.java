package cn.itcast.backproject.module.pattern.observer;

/**
 * 观察者模式 - 库存系统（观察者1）
 * 支付完成后扣减库存，取消后回滚库存
 */
public class InventoryObserver implements OrderObserver {

    @Override
    public String getName() { return "InventoryObserver"; }

    @Override
    public void onOrderEvent(OrderEvent event) {
        switch (event.getStatus()) {
            case PAID:
                System.out.println("  [库存系统] 订单 " + event.getOrderId() + " 支付完成，扣减库存");
                break;
            case CANCELLED:
                System.out.println("  [库存系统] 订单 " + event.getOrderId() + " 已取消，回滚库存");
                break;
            default:
                // 其他状态不关心
                break;
        }
    }
}
