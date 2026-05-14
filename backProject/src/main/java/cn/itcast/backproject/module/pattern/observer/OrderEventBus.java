package cn.itcast.backproject.module.pattern.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * 观察者模式 - 订单事件总线（被观察者）
 * 企业场景：订单状态变更后，库存系统、通知系统、积分系统各自独立响应，互不耦合
 */
public class OrderEventBus {

    private final List<OrderObserver> observers = new ArrayList<>();

    public void register(OrderObserver observer) {
        observers.add(observer);
        System.out.println("[EventBus] 注册观察者: " + observer.getName());
    }

    public void unregister(OrderObserver observer) {
        observers.remove(observer);
        System.out.println("[EventBus] 注销观察者: " + observer.getName());
    }

    public void publish(OrderEvent event) {
        System.out.println("\n[EventBus] 发布事件: " + event);
        for (OrderObserver observer : observers) {
            observer.onOrderEvent(event);
        }
    }
}
