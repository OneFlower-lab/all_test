package cn.itcast.backproject.module.pattern;

/**
 * 责任链模式 - 重试节点（用于safe模式）
 */
public class RetryHandler implements ChainHandler {
    
    private final int maxRetries;
    
    public RetryHandler(int maxRetries) {
        this.maxRetries = maxRetries;
    }
    
    @Override
    public String getName() {
        return "RetryHandler";
    }
    
    @Override
    public void handle(ChainRequest request, ChainHandler next) {
        request.addVisitedNode(getName());
        
        for (int i = 1; i <= maxRetries; i++) {
            System.out.println("  [RetryHandler] 第 " + i + "/" + maxRetries + " 次重试");
            if (request.isSuccess()) {
                break;
            }
        }
        
        if (next != null) {
            next.handle(request, null);
        }
    }
}
