package cn.itcast.backproject.module.pattern.proxy;

/**
 * 代理模式测试
 *
 * 企业场景：用户管理系统权限控制
 *   - ADMIN 角色：可查询、更新、删除
 *   - MANAGER 角色：可查询、更新，不能删除
 *   - USER 角色：只能查询
 *
 * 核心价值：
 *   - UserServiceImpl 只关注业务逻辑，不写任何权限代码
 *   - 权限逻辑集中在代理层，修改权限规则只改代理
 */
public class ProxyTest {

    public static void main(String[] args) {
        System.out.println("=== 代理模式测试（权限校验代理）===\n");

        UserService realService = new UserServiceImpl();

        System.out.println("--- ADMIN 角色：所有操作均可 ---");
        UserService adminProxy = new SecurityProxyUserService(realService, "ADMIN");
        System.out.println(adminProxy.getUserInfo("U001"));
        adminProxy.updateUser("U001", "{name:李四}");
        adminProxy.deleteUser("U001");

        System.out.println("\n--- MANAGER 角色：可查询和更新，不能删除 ---");
        UserService managerProxy = new SecurityProxyUserService(realService, "MANAGER");
        System.out.println(managerProxy.getUserInfo("U002"));
        managerProxy.updateUser("U002", "{name:王五}");
        try {
            managerProxy.deleteUser("U002");
        } catch (SecurityException e) {
            System.out.println("  [预期异常] " + e.getMessage());
        }

        System.out.println("\n--- USER 角色：只能查询 ---");
        UserService userProxy = new SecurityProxyUserService(realService, "USER");
        System.out.println(userProxy.getUserInfo("U003"));
        try {
            userProxy.updateUser("U003", "{name:赵六}");
        } catch (SecurityException e) {
            System.out.println("  [预期异常] " + e.getMessage());
        }

        System.out.println("\n=== 代理模式测试完成 ===");
    }
}
