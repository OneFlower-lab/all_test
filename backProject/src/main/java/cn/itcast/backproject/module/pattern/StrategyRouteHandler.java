package cn.itcast.backproject.module.pattern;

/**
 * 责任链模式 - 策略路由节点
 */
public class StrategyRouteHandler implements ChainHandler {
    
    @Override
    public String getName() {
        return "StrategyRouteHandler";
    }
    
    @Override
    public void handle(ChainRequest request, ChainHandler next) {
        request.addVisitedNode(getName());
        System.out.println("  [StrategyRouteHandler] 路由请求 id=" + request.getId());
        
        // 路由逻辑在策略模式中处理，这里只是记录
        String strategy = request.getId() % 2 == 0 ? "EVEN" : "ODD";
        System.out.println("  [StrategyRouteHandler] 路由到 " + strategy + " 策略");
        
        if (next != null) {
            next.handle(request, null);
        }
    }
}
