package cn.itcast.backproject.module.pattern;

/**
 * 策略模式 - 策略接口
 */
public interface Strategy {
    String getName();
    void execute(ChainRequest request);
}
