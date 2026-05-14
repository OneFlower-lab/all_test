package cn.itcast.backproject.module.pattern.decorator;

/**
 * 装饰器模式 - 数据服务接口
 * 企业场景：对核心服务透明地叠加缓存、日志、限流等能力
 */
public interface DataService {
    String query(String key);
}
