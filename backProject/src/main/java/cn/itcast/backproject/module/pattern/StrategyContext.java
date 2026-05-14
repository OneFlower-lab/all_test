package cn.itcast.backproject.module.pattern;

/**
 * 策略模式 - 策略上下文（根据id奇偶路由）
 */
public class StrategyContext {
    
    private final Strategy evenStrategy;
    private final Strategy oddStrategy;
    
    public StrategyContext() {
        this.evenStrategy = new EvenStrategy();
        this.oddStrategy = new OddStrategy();
    }
    
    public void execute(ChainRequest request) {
        Strategy strategy = request.getId() % 2 == 0 ? evenStrategy : oddStrategy;
        System.out.println("  [StrategyContext] 选择策略: " + strategy.getName());
        strategy.execute(request);
    }
}
