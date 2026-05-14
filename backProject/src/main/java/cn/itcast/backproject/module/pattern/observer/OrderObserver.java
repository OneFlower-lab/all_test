package cn.itcast.backproject.module.pattern.observer;

/**
 * 观察者模式 - 观察者接口
 */
public interface OrderObserver {
    String getName();
    void onOrderEvent(OrderEvent event);
}
