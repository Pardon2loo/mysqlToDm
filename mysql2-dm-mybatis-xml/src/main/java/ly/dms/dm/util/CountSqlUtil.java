package ly.dms.dm.util;

import cn.hutool.core.io.file.FileWriter;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class CountSqlUtil {




    // SQL语句统计类
    static class SqlStatement {
        String sql;
        String type; // SELECT, INSERT, UPDATE, DELETE
        int lineNumber;

        SqlStatement(String sql, String type, int lineNumber) {
            this.sql = sql;
            this.type = type;
            this.lineNumber = lineNumber;
        }
    }

    // 文件统计类
    static class FileStatistics {
        String fileName;
        String filePath;
        int totalCount = 0;
        int selectCount = 0;
        int insertCount = 0;
        int updateCount = 0;
        int deleteCount = 0;
        List<SqlStatement> sqlStatements = new ArrayList<>();

        public void addStatement(SqlStatement stmt) {
            totalCount++;
            sqlStatements.add(stmt);

            switch (stmt.type) {
                case "SELECT":
                    selectCount++;
                    break;
                case "INSERT":
                    insertCount++;
                    break;
                case "UPDATE":
                    updateCount++;
                    break;
                case "DELETE":
                    deleteCount++;
                    break;
            }
        }

        public String toSummaryString() {
            return String.format("%-50s | SELECT: %3d | INSERT: %3d | UPDATE: %3d | DELETE: %3d | TOTAL: %3d",
                    fileName, selectCount, insertCount, updateCount, deleteCount, totalCount);
        }

        public String toDetailedString() {
            StringBuilder sb = new StringBuilder();
            sb.append(getRepeatedString("-",100)).append("\n");
            sb.append("文件: ").append(fileName).append("\n");
            sb.append("路径: ").append(filePath).append("\n");
            sb.append(getRepeatedString("-",100)).append("\n");
            sb.append(String.format("统计: SELECT=%d, INSERT=%d, UPDATE=%d, DELETE=%d, TOTAL=%d\n",
                    selectCount, insertCount, updateCount, deleteCount, totalCount));
            sb.append(getRepeatedString("-",100)).append("\n");

            if (!sqlStatements.isEmpty()) {
                sb.append("SQL语句详情:\n");
                sqlStatements.forEach(stmt -> {
                    String shortSql = stmt.sql.length() > 80 ? stmt.sql.substring(0, 80) + "..." : stmt.sql;
                    sb.append(String.format("  [行%d] [%s] %s\n",
                            stmt.lineNumber, stmt.type, shortSql));
                });
            }

            return sb.toString();
        }

        public String toCSV() {
            return String.format("\"%s\",\"%s\",%d,%d,%d,%d,%d",
                    fileName, filePath.replace("\"", "\"\""),
                    selectCount, insertCount, updateCount, deleteCount, totalCount);
        }
    }

    // 全局统计类
    static class GlobalStatistics {
        int totalFiles = 0;
        int totalStatements = 0;
        int totalSelect = 0;
        int totalInsert = 0;
        int totalUpdate = 0;
        int totalDelete = 0;
        List<FileStatistics> fileStatsList = new ArrayList<>();

        public void addFileStats(FileStatistics stats) {
            fileStatsList.add(stats);

            totalSelect += stats.selectCount;
            totalInsert += stats.insertCount;
            totalUpdate += stats.updateCount;
            totalDelete += stats.deleteCount;
            totalStatements += stats.totalCount;
        }

        public void printSummary() {
            System.out.println("\n" + getRepeatedString("=",120));
            System.out.println("                   DAOMysql文件SQL语句统计报告");
            System.out.println(getRepeatedString("=",120));

            System.out.printf("\n扫描完成！共发现 %d 个DAOMysql文件\n", totalFiles);
            System.out.printf("所有文件中共有 %d 条通过append拼接的SQL语句\n\n", totalStatements);

            System.out.println("【总体统计】");
            System.out.printf("  SELECT语句: %d 条\n", totalSelect);
            System.out.printf("  INSERT语句: %d 条\n", totalInsert);
            System.out.printf("  UPDATE语句: %d 条\n", totalUpdate);
            System.out.printf("  DELETE语句: %d 条\n", totalDelete);

            if (totalStatements > 0) {
                System.out.println("\n【占比分析】");
                System.out.printf("  SELECT占比: %.2f%%\n", totalSelect * 100.0 / totalStatements);
                System.out.printf("  INSERT占比: %.2f%%\n", totalInsert * 100.0 / totalStatements);
                System.out.printf("  UPDATE占比: %.2f%%\n", totalUpdate * 100.0 / totalStatements);
                System.out.printf("  DELETE占比: %.2f%%\n", totalDelete * 100.0 / totalStatements);
            }
        }

        public void printFileSummaryTable() {
            System.out.println("\n" + getRepeatedString("-",120));
            System.out.println("文件统计汇总表:");
            System.out.println(getRepeatedString("-",120));

            // 打印表头
            System.out.printf("%-50s | %-10s | %-10s | %-10s | %-10s | %-10s\n",
                    "文件名", "SELECT", "INSERT", "UPDATE", "DELETE", "总计");
            System.out.println(getRepeatedString("-",120));

            // 打印每个文件的统计
            fileStatsList.forEach(stats -> {
                System.out.printf("%-50s | %10d | %10d | %10d | %10d | %10d\n",
                        stats.fileName.length() > 50 ? stats.fileName.substring(0, 47) + "..." : stats.fileName,
                        stats.selectCount, stats.insertCount, stats.updateCount, stats.deleteCount, stats.totalCount);
            });

            // 打印总计行
            System.out.println(getRepeatedString("-",120));
            System.out.printf("%-50s | %10d | %10d | %10d | %10d | %10d\n",
                    "总计", totalSelect, totalInsert, totalUpdate, totalDelete, totalStatements);
        }

        public void generateReports(String outputDir) throws IOException {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String reportFile = outputDir + File.separator + "daomysql_sql_report_" + timestamp + ".txt";
            String csvFile = outputDir + File.separator + "daomysql_sql_data_" + timestamp + ".csv";


            // 生成详细报告
            try (PrintWriter writer = new PrintWriter(new FileWriter(reportFile).getOutputStream())) {
                writer.println("DAOMysql文件SQL语句统计报告");
                writer.println("生成时间: " + LocalDateTime.now());
                writer.println("统计规则: 统计文件名包含'DAOMysql'的文件中通过append拼接的SQL语句");
                writer.println(getRepeatedString("=",120));

                writer.println("\n【总体统计】");
                writer.printf("扫描文件总数: %d 个\n", totalFiles);
                writer.printf("SQL语句总数: %d 条\n", totalStatements);
                writer.printf("SELECT语句: %d 条 (%.2f%%)\n", totalSelect,
                        totalStatements > 0 ? totalSelect * 100.0 / totalStatements : 0);
                writer.printf("INSERT语句: %d 条 (%.2f%%)\n", totalInsert,
                        totalStatements > 0 ? totalInsert * 100.0 / totalStatements : 0);
                writer.printf("UPDATE语句: %d 条 (%.2f%%)\n", totalUpdate,
                        totalStatements > 0 ? totalUpdate * 100.0 / totalStatements : 0);
                writer.printf("DELETE语句: %d 条 (%.2f%%)\n", totalDelete,
                        totalStatements > 0 ? totalDelete * 100.0 / totalStatements : 0);

                writer.println("\n【文件详细统计】");
                fileStatsList.forEach(stats -> {
                    writer.println("\n" + stats.toDetailedString());
                });
            }

            // 生成CSV文件
            try (PrintWriter csvWriter = new PrintWriter(new FileWriter(csvFile).getOutputStream())) {
                csvWriter.println("文件名,文件路径,SELECT数量,INSERT数量,UPDATE数量,DELETE数量,总数量");
                fileStatsList.forEach(stats -> {
                    csvWriter.println(stats.toCSV());
                });
            }

            System.out.println("\n" + getRepeatedString("=",120));
            System.out.println("报告文件已生成:");
            System.out.println("1. 详细报告: " + reportFile);
            System.out.println("2. CSV数据: " + csvFile);
            System.out.println(getRepeatedString("=",120));
        }
    }

    public static void main(String[] args) {
        // 配置参数
        String projectDir = "D:\\code\\crm-dms\\crm01-2214-dfyyc-dms";  // 要搜索的目录
        String outputDir = "D:\\opt\\logs";         // 输出报告目录

        try {
            Files.createDirectories(Paths.get(outputDir));

            System.out.println("开始扫描目录: " + projectDir);
            System.out.println("正在搜索DAOMysql文件...");

            GlobalStatistics globalStats = new GlobalStatistics();
            long startTime = System.currentTimeMillis();

            // 使用Java 8 Stream API查找并处理文件
            findAndProcessDAOMysqlFiles(projectDir, globalStats);

            long endTime = System.currentTimeMillis();
            System.out.printf("\n扫描完成！耗时: %.2f 秒\n", (endTime - startTime) / 1000.0);

            if (globalStats.totalFiles == 0) {
                System.out.println("未找到文件名包含'DAOMysql'的文件！");
                return;
            }

            // 显示统计结果
            globalStats.printSummary();
            globalStats.printFileSummaryTable();

            // 生成报告
            globalStats.generateReports(outputDir);

        } catch (Exception e) {
            System.err.println("程序执行出错: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 查找并处理所有DAOMysql文件
     */
    private static void findAndProcessDAOMysqlFiles(String projectDir, GlobalStatistics globalStats) throws IOException {
        Path startPath = Paths.get(projectDir);

        if (!Files.exists(startPath) || !Files.isDirectory(startPath)) {
            throw new IllegalArgumentException("目录不存在: " + projectDir);
        }

        // 使用Files.walk递归查找所有Java文件
        try (Stream<Path> paths = Files.walk(startPath)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> {
                        String fileName = path.getFileName().toString().toLowerCase();
                        // 查找文件名包含daomysql的Java文件
                        return fileName.contains("daomysql") && fileName.endsWith(".java");
                    })
                    .forEach(path -> {
                        try {
                            globalStats.totalFiles++;
                            processDAOMysqlFile(path.toFile(), globalStats);
                        } catch (Exception e) {
                            System.err.println("处理文件失败: " + path + " - " + e.getMessage());
                        }
                    });
        }
    }

    /**
     * 处理单个DAOMysql文件
     */
    private static void processDAOMysqlFile(File file, GlobalStatistics globalStats) throws IOException {
        FileStatistics fileStats = new FileStatistics();
        fileStats.fileName = file.getName();
        fileStats.filePath = file.getAbsolutePath();

        System.out.printf("分析文件 [%d]: %s\n", globalStats.totalFiles, fileStats.filePath);

        List<String> lines = Files.readAllLines(file.toPath());

        // 使用Java 8 Stream处理每一行
        List<SqlStatement> sqlStatements = IntStream.range(0, lines.size())
                .mapToObj(i -> {
                    String line = lines.get(i);
                    return extractSqlFromLine(line, i + 1);
                })
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .collect(Collectors.toList());

        // 处理多行append拼接的SQL
        sqlStatements.addAll(extractMultiLineAppendSql(lines));

        // 添加到文件统计
        sqlStatements.forEach(fileStats::addStatement);

        // 添加到全局统计
        globalStats.addFileStats(fileStats);

        System.out.printf("  完成！发现 %d 条SQL语句\n", fileStats.totalCount);
    }

    /**
     * 从单行中提取SQL语句
     */
    private static List<SqlStatement> extractSqlFromLine(String line, int lineNumber) {
        List<SqlStatement> statements = new ArrayList<>();

        // 模式1: .append("SQL语句")
        Pattern appendPattern = Pattern.compile("\\.append\\(\\s*[\"']([^\"']*?)[\"']\\s*\\)");
        Matcher matcher = appendPattern.matcher(line);

        while (matcher.find()) {
            String sqlContent = matcher.group(1);
            String sqlType = determineSqlType(sqlContent);
            if (!sqlType.equals("UNKNOWN")) {
                statements.add(new SqlStatement(sqlContent.trim(), sqlType, lineNumber));
            }
        }

        // 模式2: sqlBuilder.append("SQL")
        Pattern sqlBuilderPattern = Pattern.compile("(?:sql|sb|builder|buffer)\\.append\\(\\s*[\"']([^\"']*?)[\"']\\s*\\)",
                Pattern.CASE_INSENSITIVE);
        matcher = sqlBuilderPattern.matcher(line);

        while (matcher.find()) {
            String sqlContent = matcher.group(1);
            String sqlType = determineSqlType(sqlContent);
            if (!sqlType.equals("UNKNOWN")) {
                statements.add(new SqlStatement(sqlContent.trim(), sqlType, lineNumber));
            }
        }

        // 模式3: 字符串连接中的SQL片段
        Pattern stringConcatPattern = Pattern.compile("[\"']\\s*\\+\\s*[\"']([^\"']*?SELECT|INSERT|UPDATE|DELETE[^\"']*?)[\"']",
                Pattern.CASE_INSENSITIVE);
        matcher = stringConcatPattern.matcher(line);

        while (matcher.find()) {
            String sqlContent = matcher.group(1);
            String sqlType = determineSqlType(sqlContent);
            if (!sqlType.equals("UNKNOWN")) {
                statements.add(new SqlStatement(sqlContent.trim(), sqlType, lineNumber));
            }
        }

        return statements;
    }

    /**
     * 提取多行append拼接的完整SQL
     */
    private static List<SqlStatement> extractMultiLineAppendSql(List<String> lines) {
        List<SqlStatement> statements = new ArrayList<>();
        StringBuilder currentSql = new StringBuilder();
        String currentType = null;
        int startLine = -1;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);

            // 查找append调用
            Pattern appendPattern = Pattern.compile("\\.append\\(\\s*[\"']([^\"']*?)[\"']\\s*\\)");
            Matcher matcher = appendPattern.matcher(line);

            if (matcher.find()) {
                String content = matcher.group(1);

                if (startLine == -1) {
                    startLine = i + 1;
                }

                currentSql.append(content).append(" ");

                // 确定SQL类型（基于第一个有SQL关键词的片段）
                if (currentType == null) {
                    currentType = determineSqlType(content);
                }
            } else if (startLine != -1 && !isContinuationLine(line)) {
                // 当前拼接结束
                if (currentType != null && !currentType.equals("UNKNOWN")) {
                    String fullSql = currentSql.toString().trim();
                    statements.add(new SqlStatement(fullSql, currentType, startLine));
                }

                // 重置
                currentSql.setLength(0);
                currentType = null;
                startLine = -1;
            }
        }

        // 处理最后未结束的拼接
        if (currentType != null && !currentType.equals("UNKNOWN") && currentSql.length() > 0) {
            String fullSql = currentSql.toString().trim();
            statements.add(new SqlStatement(fullSql, currentType, startLine));
        }

        return statements;
    }

    /**
     * 判断是否为续行
     */
    private static boolean isContinuationLine(String line) {
        line = line.trim();
        return line.endsWith("+") ||
                line.endsWith("\\") ||
                line.matches(".*\\.append\\(.*") ||
                line.matches(".*(?:sql|sb|builder|buffer)\\s*\\.append.*");
    }

    /**
     * 确定SQL类型
     */
    private static String determineSqlType(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return "UNKNOWN";
        }

        String upperSql = sql.toUpperCase().trim();

        // 检查是否包含SQL关键词
        if (upperSql.contains("SELECT") && (upperSql.contains("FROM") || upperSql.startsWith("SELECT"))) {
            return "SELECT";
        } else if (upperSql.contains("INSERT") && upperSql.contains("INTO")) {
            return "INSERT";
        } else if (upperSql.contains("UPDATE") && upperSql.contains("SET")) {
            return "UPDATE";
        } else if (upperSql.contains("DELETE") && upperSql.contains("FROM")) {
            return "DELETE";
        } else if (upperSql.startsWith("SELECT")) {
            return "SELECT";
        } else if (upperSql.startsWith("INSERT")) {
            return "INSERT";
        } else if (upperSql.startsWith("UPDATE")) {
            return "UPDATE";
        } else if (upperSql.startsWith("DELETE")) {
            return "DELETE";
        }

        return "UNKNOWN";
    }

    /**
     * 增强版：分析StringBuilder/StringBuffer的使用模式
     */
    private static void analyzeStringBuilderPatterns(List<String> lines, FileStatistics fileStats) {
        Map<String, Integer> builderCounts = new HashMap<>();
        Map<String, List<Integer>> builderLines = new HashMap<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);

            // 查找StringBuilder/StringBuffer声明
            if (line.contains("StringBuilder") || line.contains("StringBuffer")) {
                Pattern declPattern = Pattern.compile("(StringBuilder|StringBuffer)\\s+(\\w+)\\s*=");
                Matcher matcher = declPattern.matcher(line);

                if (matcher.find()) {
                    String type = matcher.group(1);
                    String name = matcher.group(2);
                    String key = type + " " + name;

                    builderCounts.put(key, builderCounts.getOrDefault(key, 0) + 1);
                    builderLines.computeIfAbsent(key, k -> new ArrayList<>()).add(i + 1);
                }
            }
        }

        // 输出分析结果
        if (!builderCounts.isEmpty()) {
            System.out.println("  StringBuilder/StringBuffer使用分析:");
            builderCounts.forEach((key, count) -> {
                System.out.printf("    %s: 声明了 %d 次，在行: %s\n",
                        key, count, builderLines.get(key).toString());
            });
        }
    }

    private static String getRepeatedString(String str, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(str);
        }
        return sb.toString();
    }

    /**
     * 生成分析建议
     */
    private static void generateAnalysisSuggestions(GlobalStatistics stats) {
        System.out.println("\n" + getRepeatedString("=",120));
        System.out.println("分析建议:");
        System.out.println(getRepeatedString("=",120));

        if (stats.totalStatements > 50) {
            System.out.println("1. SQL语句较多，建议考虑使用MyBatis或JPA等ORM框架");
            System.out.println("2. 检查是否存在SQL注入风险，确保使用参数化查询");
        }

        if (stats.totalSelect > stats.totalStatements * 0.7) {
            System.out.println("3. SELECT语句占比过高，请检查是否需要优化查询性能");
        }

        if (stats.totalUpdate + stats.totalDelete > stats.totalStatements * 0.3) {
            System.out.println("4. 更新/删除操作较多，请确保事务管理和数据一致性");
        }

        System.out.println("5. 建议将重复的SQL片段抽取为常量或方法");
        System.out.println("6. 考虑使用PreparedStatement替代字符串拼接，提高安全性");
    }

/*
    public static void processFilesParallel(String projectDir, TestApi.GlobalStatistics globalStats) throws IOException {
        CountSqlUtil.projectDir = projectDir;
        CountSqlUtil.globalStats = globalStats;
        Path startPath = Paths.get(projectDir);

        try (Stream<Path> paths = Files.walk(startPath)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> {
                        String fileName = path.getFileName().toString().toLowerCase();
                        return fileName.contains("daomysql") && fileName.endsWith(".java");
                    })
                    .parallel() // 启用并行处理
                    .forEach(path -> {
                        try {
                            globalStats.totalFiles++;
                            processDAOMysqlFile(path.toFile(), globalStats);
                        } catch (Exception e) {
                            System.err.println("处理文件失败: " + path + " - " + e.getMessage());
                        }
                    });
        }
    }
*/
}
