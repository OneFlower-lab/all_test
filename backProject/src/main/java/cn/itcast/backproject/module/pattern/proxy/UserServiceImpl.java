package cn.itcast.backproject.module.pattern.proxy;

/**
 * 代理模式 - 真实用户服务实现
 */
public class UserServiceImpl implements UserService {

    @Override
    public String getUserInfo(String userId) {
        System.out.println("  [UserServiceImpl] 查询用户信息 userId=" + userId);
        return "{id:" + userId + ", name:张三, role:USER}";
    }

    @Override
    public void updateUser(String userId, String data) {
        System.out.println("  [UserServiceImpl] 更新用户 userId=" + userId + ", data=" + data);
    }

    @Override
    public void deleteUser(String userId) {
        System.out.println("  [UserServiceImpl] 删除用户 userId=" + userId);
    }
}
