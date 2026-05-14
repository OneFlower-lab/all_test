package cn.itcast.backproject.module.pattern.proxy;

/**
 * 代理模式 - 权限校验代理
 * 企业场景：在不修改 UserServiceImpl 的前提下，统一拦截敏感操作做权限校验和操作审计
 *
 * 代理 vs 装饰器：
 *   - 装饰器增强功能，调用方自己选择是否包装
 *   - 代理控制访问，调用方感知不到代理的存在（接口相同）
 */
public class SecurityProxyUserService implements UserService {

    private final UserService target;
    private final String currentRole; // 当前操作者角色

    public SecurityProxyUserService(UserService target, String currentRole) {
        this.target = target;
        this.currentRole = currentRole;
    }

    @Override
    public String getUserInfo(String userId) {
        // 查询操作：所有角色均可
        audit("getUserInfo", userId);
        return target.getUserInfo(userId);
    }

    @Override
    public void updateUser(String userId, String data) {
        // 更新操作：需要 ADMIN 或 MANAGER
        checkPermission("updateUser", "ADMIN", "MANAGER");
        audit("updateUser", userId);
        target.updateUser(userId, data);
    }

    @Override
    public void deleteUser(String userId) {
        // 删除操作：仅 ADMIN
        checkPermission("deleteUser", "ADMIN");
        audit("deleteUser", userId);
        target.deleteUser(userId);
    }

    private void checkPermission(String operation, String... allowedRoles) {
        for (String role : allowedRoles) {
            if (role.equals(currentRole)) return;
        }
        throw new SecurityException("[SecurityProxy] 权限不足: 角色 " + currentRole
                + " 无法执行 " + operation + "，需要角色: " + String.join("/", allowedRoles));
    }

    private void audit(String operation, String targetId) {
        System.out.println("  [SecurityProxy] 审计日志: 角色=" + currentRole
                + " 执行=" + operation + " 目标=" + targetId);
    }
}
