package cn.itcast.backproject.module.pattern.decorator;

/**
 * 装饰器模式 - 日志装饰器
 * 记录每次查询的耗时，不侵入业务代码
 */
public class LogDecorator implements DataService {

    private final DataService delegate;

    public LogDecorator(DataService delegate) {
        this.delegate = delegate;
    }

    @Override
    public String query(String key) {
        long start = System.currentTimeMillis();
        System.out.println("  [LogDecorator] 开始查询 key=" + key);
        String result = delegate.query(key);
        long cost = System.currentTimeMillis() - start;
        System.out.println("  [LogDecorator] 查询完成 key=" + key + "，耗时=" + cost + "ms，结果=" + result);
        return result;
    }
}
