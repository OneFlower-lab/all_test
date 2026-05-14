package cn.itcast.backproject.module.pattern;

/**
 * 责任链模式 - 请求对象
 */
public class ChainRequest {
    private final int id;
    private final String data;
    private boolean success = true;
    private String errorMessage;
    private final StringBuilder visitedNodes = new StringBuilder();
    private long startTime;
    private long endTime;
    
    public ChainRequest(int id, String data) {
        this.id = id;
        this.data = data;
    }
    
    public int getId() { return id; }
    public String getData() { return data; }
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getVisitedNodes() { return visitedNodes.toString(); }
    public void addVisitedNode(String node) { 
        if (visitedNodes.length() > 0) visitedNodes.append(" -> "); 
        visitedNodes.append(node);
    }
    public void start() { this.startTime = System.currentTimeMillis(); }
    public void end() { this.endTime = System.currentTimeMillis(); }
    public long getDuration() { return endTime - startTime; }
}
