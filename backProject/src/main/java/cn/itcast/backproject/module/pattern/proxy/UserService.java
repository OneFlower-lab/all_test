package cn.itcast.backproject.module.pattern.proxy;

/**
 * 代理模式 - 用户服务接口
 * 企业场景：通过静态代理在不修改业务代码的前提下增加权限校验、操作审计
 */
public interface UserService {
    String getUserInfo(String userId);
    void updateUser(String userId, String data);
    void deleteUser(String userId);
}
