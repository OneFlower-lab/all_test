package cn.itcast.backproject.module.pattern;

/**
 * 策略模式 - 偶数策略（打印）
 */
public class EvenStrategy implements Strategy {
    
    @Override
    public String getName() {
        return "EvenStrategy";
    }
    
    @Override
    public void execute(ChainRequest request) {
        System.out.println("  [" + getName() + "] 执行: 打印数据 = " + request.getData());
    }
}
