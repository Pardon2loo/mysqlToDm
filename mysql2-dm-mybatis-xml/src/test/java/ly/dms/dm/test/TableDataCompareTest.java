package ly.dms.dm.test;

import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

@SpringBootTest
public class TableDataCompareTest {

    private static final String MYSQL_DS = "master";
    private static final String DM_DS = "slave";

    private static final Set<String> EXCLUDED_TABLES = Set.of(
        "T_XAPI_LOG_INFO",
        "T_EAP_SYS_LOG",
        "T_EAP_SYS_NAVIGATION_LOG"
    );

    /**
     * 可通过 JVM 参数覆盖，示例：
     * -Ddm.schema=DMOCDMS_SIT
     */
    private static final String DM_SCHEMA = System.getProperty("dm.schema", "DMOCDMS_SIT");
    private static final int THREADS = Integer.getInteger("compare.threads", 6);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    public void compareMysqlAndDmTables() {
        List<String> issues = new ArrayList<>();
        List<String> noPkTables = new ArrayList<>();
        List<String> contentComparedTables = new ArrayList<>();

        Map<String, String> mysqlTables = loadMysqlTables();
        Map<String, String> dmTables = loadDmTables();
        Map<String, List<String>> mysqlPkMap = loadMysqlPrimaryKeysByTable();
        Map<String, List<String>> dmPkMap = loadDmPrimaryKeysByTable();

        Set<String> allTableNames = new TreeSet<>();
        allTableNames.addAll(mysqlTables.keySet());
        allTableNames.addAll(dmTables.keySet());
        allTableNames.removeAll(EXCLUDED_TABLES);

        ExecutorService executor = Executors.newFixedThreadPool(Math.max(1, THREADS));
        try {
            List<Callable<TableCompareResult>> tasks = allTableNames.stream()
                .map(table -> (Callable<TableCompareResult>) () ->
                    compareSingleTable(table, mysqlTables, dmTables, mysqlPkMap, dmPkMap))
                .collect(Collectors.toList());

            List<Future<TableCompareResult>> futures = executor.invokeAll(tasks);
            for (Future<TableCompareResult> future : futures) {
                TableCompareResult result;
                try {
                    result = future.get();
                } catch (Exception e) {
                    issues.add("任务执行失败: " + e.getMessage());
                    continue;
                }
                issues.addAll(result.issues);
                noPkTables.addAll(result.noPkTables);
                contentComparedTables.addAll(result.contentComparedTables);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("并行对比被中断", e);
        } finally {
            executor.shutdown();
        }

        Collections.sort(issues);
        Collections.sort(noPkTables);
        Collections.sort(contentComparedTables);
        Path reportPath = writeReportFile(allTableNames.size(), contentComparedTables, noPkTables, issues);
        Assertions.assertTrue(issues.isEmpty(),
            "发现数据差异或结构差异，报告文件: " + reportPath.toAbsolutePath());
    }

    private TableCompareResult compareSingleTable(String upperTableName,
                                                  Map<String, String> mysqlTables,
                                                  Map<String, String> dmTables,
                                                  Map<String, List<String>> mysqlPkMap,
                                                  Map<String, List<String>> dmPkMap) {
        TableCompareResult result = new TableCompareResult();
        String mysqlTable = mysqlTables.get(upperTableName);
        String dmTable = dmTables.get(upperTableName);

        if (mysqlTable == null) {
            result.issues.add("DM存在但MySQL不存在表: " + upperTableName);
            return result;
        }
        if (dmTable == null) {
            result.issues.add("MySQL存在但DM不存在表: " + upperTableName);
            return result;
        }

        long mysqlCount = queryForLong(MYSQL_DS,
            "SELECT COUNT(1) FROM " + quoteMysqlIdentifier(mysqlTable));
        long dmCount = queryForLong(DM_DS,
            "SELECT COUNT(1) FROM " + quoteDmIdentifier(dmTable));

        if (mysqlCount != dmCount) {
            result.issues.add("表[" + upperTableName + "]条数不一致: MySQL=" + mysqlCount + ", DM=" + dmCount);
        }

        List<String> mysqlPkColumns = mysqlPkMap.getOrDefault(upperTableName, Collections.emptyList());
        List<String> dmPkColumns = dmPkMap.getOrDefault(upperTableName, Collections.emptyList());

        if (mysqlPkColumns.isEmpty() || dmPkColumns.isEmpty()) {
            result.noPkTables.add(upperTableName + " (MySQL PK=" + mysqlPkColumns + ", DM PK=" + dmPkColumns + ")");
            return result;
        }

        if (mysqlCount == 0 && dmCount == 0) {
            result.contentComparedTables.add(upperTableName + " (空表，跳过内容对比)");
            return result;
        }

        if (!samePkSet(mysqlPkColumns, dmPkColumns)) {
            result.issues.add("表[" + upperTableName + "]主键定义不一致: MySQL=" + mysqlPkColumns + ", DM=" + dmPkColumns);
            return result;
        }

        List<String> orderedPkColumns = sortPkByMysqlOrder(mysqlPkColumns, dmPkColumns);
        Map<String, Object> mysqlTopPk = loadTopPkByOrder(MYSQL_DS, mysqlTable, orderedPkColumns);
        Map<String, Object> normMysqlTopPk = normalizeRow(mysqlTopPk);

        Map<String, Object> mysqlTopRow = loadRowByPk(MYSQL_DS, mysqlTable, orderedPkColumns, normMysqlTopPk);
        Map<String, Object> dmTopRow = loadRowByPk(DM_DS, dmTable, orderedPkColumns, normMysqlTopPk);

        if (dmTopRow.isEmpty()) {
            result.issues.add("表[" + upperTableName + "]在DM中找不到对应主键记录: " + normMysqlTopPk);
            return result;
        }
        if (!rowsEqual(mysqlTopRow, dmTopRow)) {
            result.issues.add("表[" + upperTableName + "]相同主键记录内容不一致: "
                + "PK=" + normMysqlTopPk + ", MySQL=" + mysqlTopRow + ", DM=" + dmTopRow);
        }
        result.contentComparedTables.add(upperTableName);
        return result;
    }

    private Map<String, String> loadMysqlTables() {
        String sql = "SELECT table_name FROM information_schema.tables " +
            "WHERE table_schema = (SELECT DATABASE()) AND table_type='BASE TABLE'";
        List<String> tables = queryForStringList(MYSQL_DS, sql);
        return toUpperNameMap(tables);
    }

    private Map<String, String> loadDmTables() {
        String sql = "SELECT table_name FROM all_tables WHERE owner = ?";
        List<String> tables = executeInDs(DM_DS,
            () -> jdbcTemplate.queryForList(sql, String.class, DM_SCHEMA.toUpperCase()));
        return toUpperNameMap(tables);
    }

    private Map<String, String> toUpperNameMap(List<String> tables) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String table : tables) {
            if (table == null) {
                continue;
            }
            String upper = table.toUpperCase();
            if (!EXCLUDED_TABLES.contains(upper)) {
                map.put(upper, table);
            }
        }
        return map;
    }

    private Map<String, List<String>> loadMysqlPrimaryKeysByTable() {
        String sql = "SELECT table_name, column_name FROM information_schema.key_column_usage " +
            "WHERE table_schema = (SELECT DATABASE()) AND constraint_name = 'PRIMARY' " +
            "ORDER BY table_name, ordinal_position";
        List<Map<String, Object>> rows = executeInDs(MYSQL_DS, () -> jdbcTemplate.queryForList(sql));
        return buildPkMap(rows, "TABLE_NAME", "COLUMN_NAME");
    }

    private Map<String, List<String>> loadDmPrimaryKeysByTable() {
        String sql = "SELECT a.table_name, c.column_name FROM all_constraints a " +
            "JOIN all_cons_columns c ON a.owner = c.owner AND a.constraint_name = c.constraint_name " +
            "WHERE a.owner = ? AND a.constraint_type = 'P' " +
            "ORDER BY a.table_name, c.position";
        List<Map<String, Object>> rows = executeInDs(DM_DS,
            () -> jdbcTemplate.queryForList(sql, DM_SCHEMA.toUpperCase()));
        return buildPkMap(rows, "TABLE_NAME", "COLUMN_NAME");
    }

    private Map<String, List<String>> buildPkMap(List<Map<String, Object>> rows, String tableCol, String pkCol) {
        Map<String, List<String>> pkMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object tableObj = row.get(tableCol);
            Object colObj = row.get(pkCol);
            if (tableObj == null || colObj == null) {
                continue;
            }
            String tableName = String.valueOf(tableObj).toUpperCase();
            String columnName = String.valueOf(colObj);
            pkMap.computeIfAbsent(tableName, k -> new ArrayList<>()).add(columnName);
        }
        return pkMap;
    }

    private List<String> sortPkByMysqlOrder(List<String> mysqlPk, List<String> dmPk) {
        Map<String, Integer> mysqlOrder = new HashMap<>();
        for (int i = 0; i < mysqlPk.size(); i++) {
            mysqlOrder.put(mysqlPk.get(i).toUpperCase(), i);
        }
        return dmPk.stream()
            .sorted(Comparator.comparingInt(c -> mysqlOrder.getOrDefault(c.toUpperCase(), Integer.MAX_VALUE)))
            .collect(Collectors.toList());
    }

    private boolean samePkSet(List<String> mysqlPk, List<String> dmPk) {
        Set<String> mysql = mysqlPk.stream().map(String::toUpperCase).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> dm = dmPk.stream().map(String::toUpperCase).collect(Collectors.toCollection(LinkedHashSet::new));
        return mysql.equals(dm);
    }

    private Map<String, Object> loadTopPkByOrder(String ds, String tableName, List<String> pkColumns) {
        String orderBy = pkColumns.stream()
            .map(col -> quoteIdentifierByDs(ds, col) + " DESC")
            .collect(Collectors.joining(", "));

        String pkSelectSql;
        if (MYSQL_DS.equals(ds)) {
            pkSelectSql = "SELECT " + joinQuotedColumns(ds, pkColumns) + " FROM " + quoteMysqlIdentifier(tableName)
                + " ORDER BY " + orderBy + " LIMIT 1";
        } else {
            pkSelectSql = "SELECT " + joinQuotedColumns(ds, pkColumns) + " FROM " + quoteDmIdentifier(tableName)
                + " ORDER BY " + orderBy + " FETCH FIRST 1 ROWS ONLY";
        }

        List<Map<String, Object>> keyRows = executeInDs(ds, () -> jdbcTemplate.queryForList(pkSelectSql));
        if (keyRows.isEmpty()) {
            return Collections.emptyMap();
        }
        return keyRows.get(0);
    }

    private Map<String, Object> loadRowByPk(String ds,
                                            String tableName,
                                            List<String> pkColumns,
                                            Map<String, Object> normalizedPkValues) {
        String where = pkColumns.stream()
            .map(col -> quoteIdentifierByDs(ds, col) + " = ?")
            .collect(Collectors.joining(" AND "));
        Object[] args = pkColumns.stream().map(col -> getMapValueIgnoreCase(normalizedPkValues, col)).toArray();

        String sql;
        if (MYSQL_DS.equals(ds)) {
            sql = "SELECT * FROM " + quoteMysqlIdentifier(tableName) + " WHERE " + where + " LIMIT 1";
        } else {
            sql = "SELECT * FROM " + quoteDmIdentifier(tableName) + " WHERE " + where + " FETCH FIRST 1 ROWS ONLY";
        }

        List<Map<String, Object>> rows = executeInDs(ds, () -> jdbcTemplate.queryForList(sql, args));
        if (rows.isEmpty()) {
            return Collections.emptyMap();
        }
        return normalizeRow(rows.get(0));
    }

    private String joinQuotedColumns(String ds, List<String> columns) {
        return columns.stream().map(col -> quoteIdentifierByDs(ds, col)).collect(Collectors.joining(", "));
    }

    private Object getMapValueIgnoreCase(Map<String, Object> row, String key) {
        if (row.containsKey(key)) {
            return row.get(key);
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private Map<String, Object> normalizeRow(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            result.put(entry.getKey().toUpperCase(), normalizeValue(entry.getValue()));
        }
        return result;
    }

    private Object normalizeValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().toString();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toString();
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        if (value instanceof Number number) {
            return number.toString();
        }
        return value;
    }

    private boolean rowsEqual(Map<String, Object> mysqlRow, Map<String, Object> dmRow) {
        Set<String> allKeys = new HashSet<>();
        allKeys.addAll(mysqlRow.keySet());
        allKeys.addAll(dmRow.keySet());

        for (String key : allKeys) {
            if (!Objects.equals(mysqlRow.get(key), dmRow.get(key))) {
                return false;
            }
        }
        return true;
    }

    private long queryForLong(String ds, String sql) {
        Long result = executeInDs(ds, () -> jdbcTemplate.queryForObject(sql, Long.class));
        return result == null ? 0L : result;
    }

    private List<String> queryForStringList(String ds, String sql) {
        return executeInDs(ds, () -> jdbcTemplate.queryForList(sql, String.class));
    }

    private String quoteIdentifierByDs(String ds, String identifier) {
        return MYSQL_DS.equals(ds) ? quoteMysqlIdentifier(identifier) : quoteDmIdentifier(identifier);
    }

    private String quoteMysqlIdentifier(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

    private String quoteDmIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private Path writeReportFile(int totalTables,
                                 List<String> contentComparedTables,
                                 List<String> noPkTables,
                                 List<String> issues) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path dir = Paths.get("src", "test", "resources", "compare");
        Path report = dir.resolve("table-compare-" + time + ".txt");

        StringBuilder sb = new StringBuilder();
        sb.append("表对比结果汇总").append('\n');
        sb.append("排除表: ").append(EXCLUDED_TABLES).append('\n');
        sb.append("总表数(去除排除项后): ").append(totalTables).append('\n');
        sb.append("执行内容对比的表数: ").append(contentComparedTables.size()).append('\n');
        sb.append("无主键/不做内容对比表数: ").append(noPkTables.size()).append('\n');
        sb.append("问题数: ").append(issues.size()).append('\n');
        sb.append('\n');

        List<String> emptySkippedTables = contentComparedTables.stream()
            .filter(t -> t.contains("(空表，跳过内容对比)"))
            .sorted()
            .collect(Collectors.toList());
        List<String> comparedTables = contentComparedTables.stream()
            .filter(t -> !t.contains("(空表，跳过内容对比)"))
            .sorted()
            .collect(Collectors.toList());

        sb.append("[内容已对比表]").append('\n');
        for (String table : comparedTables) {
            sb.append(" - ").append(table).append('\n');
        }
        sb.append('\n');

        sb.append("[空表(跳过内容对比)]").append('\n');
        for (String table : emptySkippedTables) {
            sb.append(" - ").append(table).append('\n');
        }
        sb.append('\n');

        sb.append("[无主键/跳过内容对比表]").append('\n');
        for (String table : noPkTables.stream().sorted().collect(Collectors.toList())) {
            sb.append(" - ").append(table).append('\n');
        }
        sb.append('\n');

        sb.append("[问题明细]").append('\n');
        appendIssueGroup(sb, "在DM中找不到对应主键记录",
            issues.stream().filter(i -> i.contains("在DM中找不到对应主键记录")).sorted().collect(Collectors.toList()));
        appendIssueGroup(sb, "相同主键记录内容不一致",
            issues.stream().filter(i -> i.contains("相同主键记录内容不一致")).sorted().collect(Collectors.toList()));
        appendIssueGroup(sb, "条数不一致",
            issues.stream().filter(i -> i.contains("条数不一致")).sorted().collect(Collectors.toList()));
        appendIssueGroup(sb, "主键定义不一致",
            issues.stream().filter(i -> i.contains("主键定义不一致")).sorted().collect(Collectors.toList()));
        appendIssueGroup(sb, "DM存在但MySQL不存在表",
            issues.stream().filter(i -> i.contains("DM存在但MySQL不存在表")).sorted().collect(Collectors.toList()));
        appendIssueGroup(sb, "MySQL存在但DM不存在表",
            issues.stream().filter(i -> i.contains("MySQL存在但DM不存在表")).sorted().collect(Collectors.toList()));

        List<String> knownTypeIssues = issues.stream().filter(i ->
            i.contains("在DM中找不到对应主键记录")
                || i.contains("相同主键记录内容不一致")
                || i.contains("条数不一致")
                || i.contains("主键定义不一致")
                || i.contains("DM存在但MySQL不存在表")
                || i.contains("MySQL存在但DM不存在表"))
            .collect(Collectors.toList());
        List<String> others = new ArrayList<>(issues);
        others.removeAll(knownTypeIssues);
        appendIssueGroup(sb, "其他问题", others.stream().sorted().collect(Collectors.toList()));

        try {
            Files.createDirectories(dir);
            Files.writeString(report, sb.toString(), StandardCharsets.UTF_8);
            return report;
        } catch (IOException e) {
            throw new RuntimeException("写入报告文件失败: " + report.toAbsolutePath(), e);
        }
    }

    private void appendIssueGroup(StringBuilder sb, String title, List<String> items) {
        if (items.isEmpty()) {
            return;
        }
        sb.append("[").append(title).append("]").append('\n');
        for (String issue : items) {
            sb.append(" - ").append(issue).append('\n');
        }
        sb.append('\n');
    }

    private <T> T executeInDs(String ds, SupplierWithException<T> supplier) {
        DynamicDataSourceContextHolder.push(ds);
        try {
            return supplier.get();
        } catch (Exception e) {
            throw new RuntimeException("在数据源[" + ds + "]执行失败: " + e.getMessage(), e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    @FunctionalInterface
    private interface SupplierWithException<T> {
        T get() throws Exception;
    }

    private static class TableCompareResult {
        private final List<String> issues = new ArrayList<>();
        private final List<String> noPkTables = new ArrayList<>();
        private final List<String> contentComparedTables = new ArrayList<>();
    }
}
