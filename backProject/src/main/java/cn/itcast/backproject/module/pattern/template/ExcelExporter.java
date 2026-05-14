package cn.itcast.backproject.module.pattern.template;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 模板方法模式 - Excel 导出实现
 * 覆盖了 notify 钩子方法，额外发送邮件
 */
public class ExcelExporter extends DataExporter {

    @Override
    protected String getFormatName() { return "ExcelExporter"; }

    @Override
    protected List<Map<String, Object>> queryData(String taskId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", i);
            row.put("name", "商品" + i);
            row.put("stock", i * 50);
            rows.add(row);
        }
        return rows;
    }

    @Override
    protected List<String> buildHeader() {
        return List.of("id", "name", "stock");
    }

    @Override
    protected String writeFile(String taskId, List<String> header, List<Map<String, Object>> data) {
        String path = "/export/" + taskId + ".xlsx";
        System.out.println("  [ExcelExporter] 写入 Excel 文件: " + path + "，共 " + data.size() + " 行");
        return path;
    }

    // 覆盖钩子：Excel 导出额外发邮件
    @Override
    protected void notify(String taskId, String filePath) {
        super.notify(taskId, filePath);
        System.out.println("  [ExcelExporter] 额外发送邮件附件: " + filePath);
    }
}
