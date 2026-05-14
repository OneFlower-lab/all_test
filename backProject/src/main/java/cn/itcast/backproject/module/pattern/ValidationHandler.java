package cn.itcast.backproject.module.pattern;

/**
 * 责任链模式 - 校验节点
 * id <= 0 时中断并返回失败
 */
public class ValidationHandler implements ChainHandler {
    
    @Override
    public String getName() {
        return "ValidationHandler";
    }
    
    @Override
    public void handle(ChainRequest request, ChainHandler next) {
        request.addVisitedNode(getName());
        System.out.println("  [ValidationHandler] 校验请求 id=" + request.getId());
        
        if (request.getId() <= 0) {
            request.setSuccess(false);
            request.setErrorMessage("Invalid id: " + request.getId() + " (id must be > 0)");
            System.out.println("  [ValidationHandler] 校验失败: id必须大于0");
            return;
        }
        
        System.out.println("  [ValidationHandler] 校验通过");
        if (next != null) {
            next.handle(request, null);
        }
    }
}
