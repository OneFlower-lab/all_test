package cn.itcast.backproject.module.pattern.template;

/**
 * 模板方法模式测试
 *
 * 企业场景：报表导出系统
 *   - 导出流程固定：查询→构建表头→写文件→通知
 *   - 格式不同（CSV/Excel），子类只实现差异部分
 *
 * 核心价值：
 *   - 消除重复的流程代码
 *   - 新增 PDF 导出只需继承 DataExporter，实现4个抽象方法
 *   - final 修饰模板方法，防止子类破坏流程
 */
public class TemplateTest {

    public static void main(String[] args) {
        System.out.println("=== 模板方法模式测试（报表导出）===\n");

        System.out.println("--- CSV 导出 ---");
        DataExporter csvExporter = new CsvExporter();
        csvExporter.export("report-2024-001");

        System.out.println("\n--- Excel 导出（覆盖 notify 钩子，额外发邮件）---");
        DataExporter excelExporter = new ExcelExporter();
        excelExporter.export("report-2024-002");

        System.out.println("\n=== 模板方法模式测试完成 ===");
    }
}
