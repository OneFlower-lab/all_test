package cn.itcast.backproject.module.pattern;

/**
 * 责任链模式 - 日志节点
 */
public class LoggingHandler implements ChainHandler {
    
    @Override
    public String getName() {
        return "LoggingHandler";
    }
    
    @Override
    public void handle(ChainRequest request, ChainHandler next) {
        request.addVisitedNode(getName());
        System.out.println("  [LoggingHandler] 记录请求日志");
        System.out.println("    - id: " + request.getId());
        System.out.println("    - data: " + request.getData());
        System.out.println("    - success: " + request.isSuccess());
        
        if (next != null) {
            next.handle(request, null);
        }
    }
}
