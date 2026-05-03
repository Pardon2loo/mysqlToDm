package ly.dms.dm.util;

import cn.hutool.core.io.file.FileWriter;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CountXmlUtil {


    static class FileStats {
        String fileName;
        String filePath;
        int selectCount = 0;
        int insertCount = 0;
        int updateCount = 0;
        int deleteCount = 0;
        int totalCount = 0;
        List<String> sampleElements = new ArrayList<>(5); // 保存样本元素

        public void addElement(String element, String type) {
            totalCount++;
            switch (type.toLowerCase()) {
                case "select":
                    selectCount++;
                    break;
                case "insert":
                    insertCount++;
                    break;
                case "update":
                    updateCount++;
                    break;
                case "delete":
                    deleteCount++;
                    break;
            }

            // 保存样本（最多5个）
            if (sampleElements.size() < 5) {
                sampleElements.add(element.length() > 80 ? element.substring(0, 80) + "..." : element);
            }
        }

        public String getSummary() {
            return String.format("%s: SELECT=%d, INSERT=%d, UPDATE=%d, DELETE=%d, TOTAL=%d",
                    fileName, selectCount, insertCount, updateCount, deleteCount, totalCount);
        }

        private static String getRepeatedString(String str, int count) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < count; i++) {
                sb.append(str);
            }
            return sb.toString();
        }

        public String getDetailedInfo() {
            StringBuilder sb = new StringBuilder();
            sb.append(getRepeatedString("=",80)).append("\n");
            sb.append("文件: ").append(fileName).append("\n");
            sb.append("路径: ").append(filePath).append("\n");
            sb.append(getRepeatedString("-",60)).append("\n");
            sb.append("统计结果:\n");
            sb.append("  SELECT语句: ").append(selectCount).append(" 个\n");
            sb.append("  INSERT语句: ").append(insertCount).append(" 个\n");
            sb.append("  UPDATE语句: ").append(updateCount).append(" 个\n");
            sb.append("  DELETE语句: ").append(deleteCount).append(" 个\n");
            sb.append("  总计: ").append(totalCount).append(" 个\n");

            if (!sampleElements.isEmpty()) {
                sb.append("\n样本元素:\n");
                for (int i = 0; i < sampleElements.size(); i++) {
                    sb.append("  ").append(i + 1).append(". ").append(sampleElements.get(i)).append("\n");
                }
            }

            return sb.toString();
        }

        public String toCSV() {
            return String.format("\"%s\",\"%s\",%d,%d,%d,%d,%d",
                    fileName, filePath.replace("\"", "\"\""),
                    selectCount, insertCount, updateCount, deleteCount, totalCount);
        }
    }

    // 全局统计
    static class GlobalStats {
        int totalFiles = 0;
        int totalSelect = 0;
        int totalInsert = 0;
        int totalUpdate = 0;
        int totalDelete = 0;
        int totalElements = 0;
        List<FileStats> allFileStats = new ArrayList<>();
        Map<String, FileStats> fileStatsMap = new LinkedHashMap<>();

        public void addFileStats(FileStats stats) {
            allFileStats.add(stats);
            fileStatsMap.put(stats.filePath, stats);

            totalSelect += stats.selectCount;
            totalInsert += stats.insertCount;
            totalUpdate += stats.updateCount;
            totalDelete += stats.deleteCount;
            totalElements += stats.totalCount;
        }

        public void printSummary() {
            System.out.println("\n" + getRepeatedString("=",100));
            System.out.println("                    XML文件SQL元素统计报告");
            System.out.println(getRepeatedString("=",100));

            System.out.printf("\n扫描完成！共分析了 %d 个XML文件\n", totalFiles);
            System.out.printf("共发现 %d 个SQL元素\n\n", totalElements);

            System.out.println("【总体统计】");
            System.out.printf("  <select> 元素: %d 个\n", totalSelect);
            System.out.printf("  <insert> 元素: %d 个\n", totalInsert);
            System.out.printf("  <update> 元素: %d 个\n", totalUpdate);
            System.out.printf("  <delete> 元素: %d 个\n", totalDelete);

            if (totalElements > 0) {
                System.out.println("\n【占比分析】");
                System.out.printf("  SELECT占比: %.2f%%\n", totalSelect * 100.0 / totalElements);
                System.out.printf("  INSERT占比: %.2f%%\n", totalInsert * 100.0 / totalElements);
                System.out.printf("  UPDATE占比: %.2f%%\n", totalUpdate * 100.0 / totalElements);
                System.out.printf("  DELETE占比: %.2f%%\n", totalDelete * 100.0 / totalElements);

                System.out.println("\n【SQL元素密度】");
                System.out.printf("  平均每个文件: %.2f 个SQL元素\n", (double) totalElements / totalFiles);
                System.out.printf("  文件平均分布: SELECT:%.1f, INSERT:%.1f, UPDATE:%.1f, DELETE:%.1f\n",
                        (double) totalSelect / totalFiles,
                        (double) totalInsert / totalFiles,
                        (double) totalUpdate / totalFiles,
                        (double) totalDelete / totalFiles);
            }
        }

        public void printTopFiles() {
            System.out.println("\n【SQL元素最多的文件】");

            // 按总数排序
            allFileStats.sort((a, b) -> Integer.compare(b.totalCount, a.totalCount));

            int limit = Math.min(15, allFileStats.size());
            for (int i = 0; i < limit; i++) {
                FileStats stats = allFileStats.get(i);
                System.out.printf("  %2d. %-40s: 总计=%d (S:%d, I:%d, U:%d, D:%d)\n",
                        i + 1, stats.fileName, stats.totalCount,
                        stats.selectCount, stats.insertCount, stats.updateCount, stats.deleteCount);
            }
        }

        public void printAllFiles() {
            System.out.println("\n" + getRepeatedString("=",100));
            System.out.println("                    每个文件的详细统计");
            System.out.println(getRepeatedString("=",100));

            for (FileStats stats : allFileStats) {
                System.out.println("\n" + stats.getDetailedInfo());
            }
        }

        public void generateReports(String outputDir) throws IOException {
            String timestamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String reportFile = outputDir + File.separator + "xml_sql_elements_report_" + timestamp + ".txt";
            String csvFile = outputDir + File.separator + "xml_sql_elements_data_" + timestamp + ".csv";

            // 1. 生成详细文本报告
            try (PrintWriter writer = new PrintWriter(new FileWriter(reportFile).getOutputStream())) {
                writer.println("XML文件SQL元素统计报告");
                writer.println("生成时间: " + new Date());
                writer.println("统计规则: 统计以<select、<insert、<update、<delete开头的完整XML元素");
                writer.println(getRepeatedString("=",120));

                writer.println("\n【总体统计】");
                writer.printf("扫描XML文件总数: %d 个\n", totalFiles);
                writer.printf("SQL元素总数: %d 个\n", totalElements);
                writer.printf("<select> 元素: %d 个 (%.2f%%)\n", totalSelect,
                        totalElements > 0 ? totalSelect * 100.0 / totalElements : 0);
                writer.printf("<insert> 元素: %d 个 (%.2f%%)\n", totalInsert,
                        totalElements > 0 ? totalInsert * 100.0 / totalElements : 0);
                writer.printf("<update> 元素: %d 个 (%.2f%%)\n", totalUpdate,
                        totalElements > 0 ? totalUpdate * 100.0 / totalElements : 0);
                writer.printf("<delete> 元素: %d 个 (%.2f%%)\n", totalDelete,
                        totalElements > 0 ? totalDelete * 100.0 / totalElements : 0);

                writer.println("\n【文件统计排名】");
                allFileStats.sort((a, b) -> Integer.compare(b.totalCount, a.totalCount));
                for (int i = 0; i < allFileStats.size(); i++) {
                    FileStats stats = allFileStats.get(i);
                    writer.printf("%3d. %-50s: 总计=%d (S:%d, I:%d, U:%d, D:%d)\n",
                            i + 1, stats.fileName, stats.totalCount,
                            stats.selectCount, stats.insertCount, stats.updateCount, stats.deleteCount);
                }

                writer.println("\n【每个文件详细统计】");
                for (FileStats stats : allFileStats) {
                    writer.println("\n" + stats.getDetailedInfo());
                }
            }

            // 2. 生成CSV文件
            try (PrintWriter csvWriter = new PrintWriter(new FileWriter(csvFile).getOutputStream())) {
                csvWriter.println("文件名,文件路径,SELECT数量,INSERT数量,UPDATE数量,DELETE数量,总数量");
                for (FileStats stats : allFileStats) {
                    csvWriter.println(stats.toCSV());
                }
            }

            System.out.println("\n" + getRepeatedString("=",100));
            System.out.println("报告文件已生成:");
            System.out.println("1. 详细报告: " + reportFile);
            System.out.println("2. CSV数据: " + csvFile);
            System.out.println(getRepeatedString("=",100));
        }

        public void generateSummaryChart() {
            if (totalElements == 0) return;

            System.out.println("\n" + getRepeatedString("=",80));
            System.out.println("                 SQL元素分布图表");
            System.out.println(getRepeatedString("=",80));

            int maxCount = Math.max(Math.max(totalSelect, totalInsert),
                    Math.max(totalUpdate, totalDelete));

            System.out.println("\n<select> 元素:");
            printBar(totalSelect, maxCount, totalElements);

            System.out.println("\n<insert> 元素:");
            printBar(totalInsert, maxCount, totalElements);

            System.out.println("\n<update> 元素:");
            printBar(totalUpdate, maxCount, totalElements);

            System.out.println("\n<delete> 元素:");
            printBar(totalDelete, maxCount, totalElements);
        }

        private void printBar(int count, int maxCount, int total) {
            if (maxCount == 0) return;

            int barLength = (int) ((count * 40.0) / maxCount);
            double percentage = total > 0 ? (count * 100.0) / total : 0;

            System.out.printf("  [%s] %d 个元素 (%.1f%%)\n",
                    getRepeatedString(" ",Math.max(0, barLength)), count, percentage);
        }

        private static String getRepeatedString(String str, int count) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < count; i++) {
                sb.append(str);
            }
            return sb.toString();
        }
    }

    // SQL元素模式匹配器
    static class SqlElementMatcher {
        // 匹配完整的SQL元素：从<select到</select>
        private static final Pattern SELECT_PATTERN = Pattern.compile(
                "<select\\b[^>]*>([\\s\\S]*?)</select>",
                Pattern.CASE_INSENSITIVE
        );

        private static final Pattern INSERT_PATTERN = Pattern.compile(
                "<insert\\b[^>]*>([\\s\\S]*?)</insert>",
                Pattern.CASE_INSENSITIVE
        );

        private static final Pattern UPDATE_PATTERN = Pattern.compile(
                "<update\\b[^>]*>([\\s\\S]*?)</update>",
                Pattern.CASE_INSENSITIVE
        );

        private static final Pattern DELETE_PATTERN = Pattern.compile(
                "<delete\\b[^>]*>([\\s\\S]*?)</delete>",
                Pattern.CASE_INSENSITIVE
        );

        // 匹配自闭合标签：<select id="..." />
        private static final Pattern SELF_CLOSING_SELECT = Pattern.compile(
                "<select\\b[^>]*/>",
                Pattern.CASE_INSENSITIVE
        );

        private static final Pattern SELF_CLOSING_INSERT = Pattern.compile(
                "<insert\\b[^>]*/>",
                Pattern.CASE_INSENSITIVE
        );

        private static final Pattern SELF_CLOSING_UPDATE = Pattern.compile(
                "<update\\b[^>]*/>",
                Pattern.CASE_INSENSITIVE
        );

        private static final Pattern SELF_CLOSING_DELETE = Pattern.compile(
                "<delete\\b[^>]*/>",
                Pattern.CASE_INSENSITIVE
        );

        public static List<SqlElement> findSqlElements(String content) {
            List<SqlElement> elements = new ArrayList<>();

            // 查找完整的元素
            findElements(SELECT_PATTERN, content, "select", elements);
            findElements(INSERT_PATTERN, content, "insert", elements);
            findElements(UPDATE_PATTERN, content, "update", elements);
            findElements(DELETE_PATTERN, content, "delete", elements);

            // 查找自闭合元素
            findSelfClosingElements(SELF_CLOSING_SELECT, content, "select", elements);
            findSelfClosingElements(SELF_CLOSING_INSERT, content, "insert", elements);
            findSelfClosingElements(SELF_CLOSING_UPDATE, content, "update", elements);
            findSelfClosingElements(SELF_CLOSING_DELETE, content, "delete", elements);

            return elements;
        }

        private static void findElements(Pattern pattern, String content, String type, List<SqlElement> elements) {
            Matcher matcher = pattern.matcher(content);
            while (matcher.find()) {
                String fullElement = matcher.group(0);
                String innerContent = matcher.group(1);
                elements.add(new SqlElement(fullElement, type, innerContent));
            }
        }

        private static void findSelfClosingElements(Pattern pattern, String content, String type, List<SqlElement> elements) {
            Matcher matcher = pattern.matcher(content);
            while (matcher.find()) {
                String fullElement = matcher.group(0);
                elements.add(new SqlElement(fullElement, type, ""));
            }
        }
    }

    // SQL元素对象
    static class SqlElement {
        String fullElement;
        String type;
        String innerContent;

        public SqlElement(String fullElement, String type, String innerContent) {
            this.fullElement = fullElement.trim();
            this.type = type.toLowerCase();
            this.innerContent = innerContent.trim();
        }

        @Override
        public String toString() {
            return String.format("[%s] %s", type.toUpperCase(),
                    fullElement.length() > 60 ? fullElement.substring(0, 60) + "..." : fullElement);
        }
    }

    public static void main(String[] args) {
        // 配置参数
        String searchDir = "D:\\code\\crm-dms\\crm01-2214-dfyyc-dms";  // 要搜索的目录
        String outputDir = "D:\\opt\\logs";         // 输出报告目录

        try {
            // 创建输出目录
            Files.createDirectories(Paths.get(outputDir));

            System.out.println("开始扫描目录: " + searchDir);
            System.out.println("正在递归搜索所有XML文件...");

            GlobalStats globalStats = new GlobalStats();
            long startTime = System.currentTimeMillis();

            // 递归扫描XML文件
            scanXmlFilesRecursively(searchDir, globalStats);

            long endTime = System.currentTimeMillis();
            double elapsedSeconds = (endTime - startTime) / 1000.0;

            System.out.printf("\n扫描完成！耗时: %.2f 秒\n", elapsedSeconds);

            // 显示统计摘要
            globalStats.printSummary();

            // 显示Top文件
            globalStats.printTopFiles();

            // 生成图表
            globalStats.generateSummaryChart();

            // 询问是否显示详细统计
            System.out.print("\n是否显示每个文件的详细统计？(y/n): ");
            Scanner scanner = new Scanner(System.in);
            if (scanner.nextLine().equalsIgnoreCase("y")) {
                globalStats.printAllFiles();
            }

            // 生成报告文件
            globalStats.generateReports(outputDir);

            scanner.close();

        } catch (Exception e) {
            System.err.println("程序执行出错: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 递归扫描目录下的所有XML文件
     */
    private static void scanXmlFilesRecursively(String dirPath, GlobalStats globalStats) throws IOException {
        Path startPath = Paths.get(dirPath);

        if (!Files.exists(startPath) || !Files.isDirectory(startPath)) {
            System.err.println("目录不存在: " + dirPath);
            return;
        }

        // 使用Files.walk递归遍历所有文件
        Files.walk(startPath)
                .filter(path -> {
                    String fileName = path.getFileName().toString().toLowerCase();
                    return fileName.endsWith(".xml") && Files.isRegularFile(path);
                })
                .forEach(path -> {
                    try {
                        globalStats.totalFiles++;
                        processXmlFile(path.toFile(), globalStats);
                    } catch (Exception e) {
                        System.err.println("处理文件失败: " + path + " - " + e.getMessage());
                    }
                });
    }

    /**
     * 处理单个XML文件
     */
    private static void processXmlFile(File xmlFile, GlobalStats globalStats) {
        FileStats fileStats = new FileStats();
        fileStats.fileName = xmlFile.getName();
        fileStats.filePath = xmlFile.getAbsolutePath();

        System.out.printf("分析文件 [%d]: %s\n",
                globalStats.totalFiles, xmlFile.getAbsolutePath());

        try {
            String content = new String(Files.readAllBytes(xmlFile.toPath()), "UTF-8");

            // 查找所有SQL元素
            List<SqlElement> sqlElements = SqlElementMatcher.findSqlElements(content);

            // 统计元素
            for (SqlElement element : sqlElements) {
                fileStats.addElement(element.fullElement, element.type);
            }

            // 添加到全局统计
            globalStats.addFileStats(fileStats);

            System.out.printf("  完成！发现 %d 个SQL元素\n", fileStats.totalCount);

        } catch (IOException e) {
            System.err.println("  读取文件失败: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("  分析文件失败: " + e.getMessage());
        }
    }

    /**
     * 扩展功能：分析SQL元素属性
     */
    private static void analyzeSqlElementAttributes(FileStats stats, List<SqlElement> elements) {
        Map<String, Integer> idCounts = new HashMap<>();
        Set<String> uniqueIds = new HashSet<>();

        for (SqlElement element : elements) {
            // 提取id属性
            String elementText = element.fullElement;
            Pattern idPattern = Pattern.compile("id\\s*=\\s*[\"']([^\"']*)[\"']", Pattern.CASE_INSENSITIVE);
            Matcher matcher = idPattern.matcher(elementText);

            if (matcher.find()) {
                String id = matcher.group(1);
                idCounts.put(id, idCounts.getOrDefault(id, 0) + 1);
                uniqueIds.add(id);
            }
        }

        // 如果有重复的id，输出警告
        for (Map.Entry<String, Integer> entry : idCounts.entrySet()) {
            if (entry.getValue() > 1) {
                System.out.printf("  警告: id='%s' 重复了 %d 次\n", entry.getKey(), entry.getValue());
            }
        }
    }

    /**
     * 扩展功能：按命名空间分组统计
     */
    private static void analyzeByNamespace(List<SqlElement> elements) {
        Map<String, Integer> namespaceStats = new HashMap<>();
        Pattern nsPattern = Pattern.compile("xmlns\\s*:\\s*(\\w+)\\s*=", Pattern.CASE_INSENSITIVE);

        for (SqlElement element : elements) {
            Matcher matcher = nsPattern.matcher(element.fullElement);
            if (matcher.find()) {
                String namespace = matcher.group(1);
                namespaceStats.put(namespace, namespaceStats.getOrDefault(namespace, 0) + 1);
            }
        }

        if (!namespaceStats.isEmpty()) {
            System.out.println("  命名空间统计:");
            for (Map.Entry<String, Integer> entry : namespaceStats.entrySet()) {
                System.out.printf("    %s: %d 个元素\n", entry.getKey(), entry.getValue());
            }
        }
    }
}

// 可选的扩展：实时进度显示
class ProgressTracker {
    private int totalFiles;
    private int processedFiles;
    private long startTime;

    public ProgressTracker(int totalFiles) {
        this.totalFiles = totalFiles;
        this.processedFiles = 0;
        this.startTime = System.currentTimeMillis();
    }

    public void fileProcessed() {
        processedFiles++;
        if (processedFiles % 10 == 0) {
            long currentTime = System.currentTimeMillis();
            double elapsedSeconds = (currentTime - startTime) / 1000.0;
            double filesPerSecond = processedFiles / elapsedSeconds;
            double estimatedRemaining = (totalFiles - processedFiles) / filesPerSecond;

            System.out.printf("进度: %d/%d (%.1f%%) 速度: %.1f 文件/秒 预计剩余: %.1f 秒\n",
                    processedFiles, totalFiles,
                    processedFiles * 100.0 / totalFiles,
                    filesPerSecond, estimatedRemaining);
        }
    }
}
