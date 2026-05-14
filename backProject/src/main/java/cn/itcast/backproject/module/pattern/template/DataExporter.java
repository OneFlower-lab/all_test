package cn.itcast.backproject.module.pattern.template;

import java.util.List;
import java.util.Map;

/**
 * 模板方法模式 - 数据导出抽象类
 * 企业场景：报表导出流程固定（查询→转换→写文件→通知），格式可变
 *
 * 模板方法定义骨架：
 *   1. queryData()   - 查询数据（子类实现）
 *   2. buildHeader() - 构建表头（子类实现）
 *   3. writeFile()   - 写入文件（子类实现）
 *   4. notify()      - 发送通知（公共实现，可覆盖）
 */
public abstract class DataExporter {

    // 模板方法，final 禁止子类改变流程
    public final void export(String taskId) {
        System.out.println("[" + getFormatName() + "] 开始导出任务: " + taskId);
        List<Map<String, Object>> data = queryData(taskId);
        System.out.println("[" + getFormatName() + "] 查询到 " + data.size() + " 条数据");
        List<String> header = buildHeader();
        String filePath = writeFile(taskId, header, data);
        notify(taskId, filePath);
        System.out.println("[" + getFormatName() + "] 导出完成: " + filePath);
    }

    protected abstract String getFormatName();
    protected abstract List<Map<String, Object>> queryData(String taskId);
    protected abstract List<String> buildHeader();
    protected abstract String writeFile(String taskId, List<String> header, List<Map<String, Object>> data);

    // 钩子方法：默认实现，子类可覆盖
    protected void notify(String taskId, String filePath) {
        System.out.println("[" + getFormatName() + "] 通知用户文件已就绪: " + filePath);
    }
}
