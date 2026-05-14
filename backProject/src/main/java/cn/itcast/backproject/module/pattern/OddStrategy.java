package cn.itcast.backproject.module.pattern;

/**
 * 策略模式 - 奇数策略（sleep 5ms）
 */
public class OddStrategy implements Strategy {
    private static final int SLEEP_DELAY_MS = 5;
    
    @Override
    public String getName() {
        return "OddStrategy";
    }
    
    @Override
    public void execute(ChainRequest request) {
        System.out.println("  [" + getName() + "] 执行: 模拟处理 " + SLEEP_DELAY_MS + "ms");
        try {
            Thread.sleep(SLEEP_DELAY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
