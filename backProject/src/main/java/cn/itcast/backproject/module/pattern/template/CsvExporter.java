package cn.itcast.backproject.module.pattern.template;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 模板方法模式 - CSV 导出实现
 */
public class CsvExporter extends DataExporter {

    @Override
    protected String getFormatName() { return "CsvExporter"; }

    @Override
    protected List<Map<String, Object>> queryData(String taskId) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", i);
            row.put("name", "用户" + i);
            row.put("amount", i * 100.0);
            rows.add(row);
        }
        return rows;
    }

    @Override
    protected List<String> buildHeader() {
        return List.of("id", "name", "amount");
    }

    @Override
    protected String writeFile(String taskId, List<String> header, List<Map<String, Object>> data) {
        String path = "/export/" + taskId + ".csv";
        System.out.println("  [CsvExporter] 写入 CSV 文件: " + path);
        System.out.println("  表头: " + String.join(",", header));
        for (Map<String, Object> row : data) {
            System.out.println("  行: " + row.get("id") + "," + row.get("name") + "," + row.get("amount"));
        }
        return path;
    }
}
