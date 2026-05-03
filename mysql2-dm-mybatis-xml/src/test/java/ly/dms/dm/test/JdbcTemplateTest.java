//package ly.dms.dm.test;
//
//import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
//import com.fasterxml.jackson.core.type.TypeReference;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.fasterxml.jackson.databind.SerializationFeature;
//import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
//import com.ly.MyJdbcTemplate;
//import com.ly.mp.wm.basedata.idal.dm.PartListDAODM;
//import com.ly.mp.wm.basedata.idal.mysql.PartListDAOMysql;
//import com.ly.mp.wm.warehouse.idal.dm.ReplenishmentDAODM;
//import com.ly.mp.wm.warehouse.idal.dm.TransfromDAODM;
//import com.ly.mp.wm.warehouse.idal.mysql.ReplenishmentDAOMysql;
//import com.ly.mp.wm.warehouse.idal.mysql.ReturnOrderDAOMysql;
//import com.ly.mp.wm.warehouse.idal.mysql.TransfromDAOMysql;
//import ly.dms.dm.entity.dto.QueryResultDiff;
//import org.apache.ibatis.annotations.Param;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.context.ApplicationContext;
//import org.springframework.transaction.PlatformTransactionManager;
//import org.springframework.transaction.TransactionDefinition;
//import org.springframework.transaction.TransactionStatus;
//import org.springframework.transaction.support.DefaultTransactionDefinition;
//
//import java.lang.reflect.Array;
//import java.lang.reflect.InvocationTargetException;
//import java.lang.reflect.Method;
//import java.lang.reflect.Parameter;
//import java.nio.charset.StandardCharsets;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//import java.util.*;
//
//@SpringBootTest
//public class JdbcTemplateTest {
//    @Autowired
//    private ApplicationContext applicationContext;
//
//    @Autowired
//    private PlatformTransactionManager transactionManager;
//
//    private final ObjectMapper objectMapper = new ObjectMapper()
//        .registerModule(new JavaTimeModule())
//        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
//
//
//    @Test
//    public void testAllMethodsComparison() {
//        // 测试所有方法的MySQL与达梦数据库结果对比
//        System.out.println("开始对比所有方法的结果...");
//
//        testAllMethodsComparison(PartListDAOMysql.class, PartListDAODM.class);
//        System.out.println("所有方法对比完成！");
//    }
//
//    private void testAllMethodsComparison(Class<?> mysqlClass, Class<?> dmClass) {
//        CompareReport report = createReport(mysqlClass, dmClass);
//        Object mysqlBean = applicationContext.getBean(mysqlClass);
//        Object dmBean = applicationContext.getBean(dmClass);
//
//        Map<String, MethodConfig> configs = loadConfigs(findParamsFile(mysqlClass, dmClass));
//        Method[] methods = mysqlClass.getMethods();
//
//        for (Method method : methods) {
//            if (method.getDeclaringClass() == Object.class ||
//                "com.baomidou.mybatisplus.core.mapper.BaseMapper".equals(method.getDeclaringClass().getName())) {
//                continue;
//            }
//
//            Method dmMethod = findMatchingMethod(dmClass, method);
//            if (dmMethod == null) {
//                report.addRecord(new CompareRecord(method.getName(), "UNKNOWN", null, null, null,
//                    null, null, true, false, "Method not found in DM mapper", null));
//                continue;
//            }
//
//            Object[] params = buildParams(method, configs.get(method.getName()));
//            if (params == null) {
//                report.addRecord(new CompareRecord(method.getName(), "UNKNOWN", null, null, null,
//                    null, null, true, false, "Missing params config", null));
//                continue;
//            }
//            Object[] mysqlParams = deepCopyParams(params);
//            Object[] dmParams = deepCopyParams(params);
//
//            Object paramsDisplay = buildParamsDisplay(method, params, configs.get(method.getName()));
//            testMethodAuto(method.getName(), paramsDisplay, report,
//                () -> invokeMethod(mysqlBean, method, mysqlParams),
//                () -> invokeMethod(dmBean, dmMethod, dmParams));
//        }
//
//        writeReport(report);
//    }
//
//
//    /**
//     * 对比两个方法返回的结果
//     */
//    private void testQueryComparison(String methodName,
//                                     Object params,
//                                     CompareReport report,
//                                     java.util.function.Supplier<?> mysqlMethod,
//                                     java.util.function.Supplier<?> dmMethod) {
//        System.out.println("\n正在对比方法: " + methodName);
//
//        try {
//            ExecutionResult mysqlExec = unwrapExecutionResult(mysqlMethod);
//            ExecutionResult dmExec = unwrapExecutionResult(dmMethod);
//
//            if (mysqlExec.error != null || dmExec.error != null) {
//                String errorMessage = buildErrorMessage(mysqlExec.error, dmExec.error);
//                report.addRecord(new CompareRecord(methodName, "QUERY", params, mysqlExec.sql, dmExec.sql,
//                    mysqlExec.result, dmExec.result, true, false, errorMessage, null));
//                System.out.println("方法 " + methodName + " 比较时出现异常: " + errorMessage);
//                return;
//            }
//
//            Object mysqlResult = mysqlExec.result;
//            Object dmResult = dmExec.result;
//
//            boolean hasDiff;
//            String diffDetails;
//
//            if (mysqlResult instanceof List && dmResult instanceof List) {
//                List<?> mysqlList = (List<?>) mysqlResult;
//                List<?> dmList = (List<?>) dmResult;
//                QueryResultDiff diff = compareListResults(methodName, mysqlList, dmList, report.displayName);
//                hasDiff = diff.hasDifferences();
//                diffDetails = hasDiff ? formatDifferences(diff) : "无差异";
//            } else {
//                hasDiff = !Objects.equals(mysqlResult, dmResult);
//                diffDetails = hasDiff ? ("MySQL=" + mysqlResult + " | DM=" + dmResult) : "无差异";
//            }
//
//            if (hasDiff) {
//                System.out.println("方法 " + methodName + " 存在差异:");
//                System.out.println("  差异详情: " + diffDetails);
//                report.addRecord(new CompareRecord(methodName, "QUERY", params, mysqlExec.sql, dmExec.sql,
//                    mysqlResult, dmResult, false, true, null, diffDetails));
//            } else {
//                System.out.println("方法 " + methodName + " 结果一致 ✓");
//                report.addRecord(new CompareRecord(methodName, "QUERY", params, mysqlExec.sql, dmExec.sql,
//                    mysqlResult, dmResult, false, false, null, "无差异"));
//            }
//        } catch (Exception e) {
//            String errorMessage = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
//            report.addRecord(new CompareRecord(methodName, "QUERY", params, null, null,
//                null, null, true, false, errorMessage, null));
//            System.out.println("方法 " + methodName + " 比较时出现异常: " + errorMessage);
//        }
//    }
//
//    private void testMethodAuto(String methodName,
//                                Object params,
//                                CompareReport report,
//                                java.util.function.Supplier<?> mysqlMethod,
//                                java.util.function.Supplier<?> dmMethod) {
//        ExecutionResult mysqlExec = executeMethod("master", mysqlMethod);
//        String methodType = mysqlExec.methodType != null ? mysqlExec.methodType : "QUERY";
//
//        if ("MODIFY".equals(methodType)) {
//            testModifyExecution(methodName, params, report, () -> mysqlExec, () -> executeMethod("slave", dmMethod));
//            return;
//        }
//        testQueryComparison(methodName, params, report, () -> mysqlExec, () -> executeMethod("slave", dmMethod));
//    }
//
//    /**
//     * 执行增删改方法（记录 SQL 与影响行数）
//     */
//    private void testModifyExecution(String methodName,
//                                     Object params,
//                                     CompareReport report,
//                                     java.util.function.Supplier<?> mysqlMethod,
//                                     java.util.function.Supplier<?> dmMethod) {
//        System.out.println("\n正在执行方法: " + methodName);
//
//        try {
//            ExecutionResult mysqlExec = unwrapExecutionResult(mysqlMethod);
//            ExecutionResult dmExec = unwrapExecutionResult(dmMethod);
//
//            if (mysqlExec.error != null || dmExec.error != null) {
//                String errorMessage = buildErrorMessage(mysqlExec.error, dmExec.error);
//                report.addRecord(new CompareRecord(methodName, "MODIFY", params, mysqlExec.sql, dmExec.sql,
//                    mysqlExec.result, dmExec.result, true, false, errorMessage, null));
//                System.out.println("方法 " + methodName + " 执行时出现异常: " + errorMessage);
//                return;
//            }
//
//            boolean hasDiff = isAffectedRowsDifferent(mysqlExec.result, dmExec.result);
//            report.addRecord(new CompareRecord(methodName, "MODIFY", params, mysqlExec.sql, dmExec.sql,
//                mysqlExec.result, dmExec.result, false, hasDiff, null, null));
//        } catch (Exception e) {
//            String errorMessage = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
//            report.addRecord(new CompareRecord(methodName, "MODIFY", params, null, null,
//                null, null, true, false, errorMessage, null));
//            System.out.println("方法 " + methodName + " 执行时出现异常: " + errorMessage);
//        }
//    }
//
//    /**
//     * 格式化差异信息
//     */
//    private String formatDifferences(ly.dms.dm.entity.dto.QueryResultDiff diff) {
//        StringBuilder sb = new StringBuilder();
//
//        if (!diff.getMysqlOnlyFields().isEmpty()) {
//            sb.append("MySQL独有字段: ").append(diff.getMysqlOnlyFields()).append("; ");
//        }
//
//        if (!diff.getDmOnlyFields().isEmpty()) {
//            sb.append("DM独有字段: ").append(diff.getDmOnlyFields()).append("; ");
//        }
//
//        if (!diff.getDifferentValues().isEmpty()) {
//            sb.append("值不同字段: ");
//            int count = 0;
//            for (Map.Entry<String, ly.dms.dm.entity.dto.FieldValueDiff> entry : diff.getDifferentValues().entrySet()) {
//                if (count > 0) sb.append(", ");
//                sb.append(entry.getKey()).append(": MySQL=").append(entry.getValue().getMysqlValue()).append(" | DM=").append(entry.getValue().getDmValue());
//                count++;
//                if (count >= 5) {  // 限制显示前5个差异，避免输出过多
//                    sb.append("...还有其他差异");
//                    break;
//                }
//            }
//        }
//
//        return sb.length() > 0 ? sb.toString() : "无差异";
//    }
//
//    private QueryResultDiff compareListResults(String methodName, List<?> mysqlList, List<?> dmList, String displayName) {
//        QueryResultDiff diff = new QueryResultDiff(methodName, displayName + " Comparison");
//        if (mysqlList.size() != dmList.size()) {
//            diff.getDifferentValues().put("__size__", new ly.dms.dm.entity.dto.FieldValueDiff(mysqlList.size(), dmList.size()));
//            return diff;
//        }
//
//        for (int i = 0; i < mysqlList.size(); i++) {
//            Object mysqlItem = mysqlList.get(i);
//            Object dmItem = dmList.get(i);
//
//            if (mysqlItem instanceof Map && dmItem instanceof Map) {
//                Map<?, ?> mysqlRow = (Map<?, ?>) mysqlItem;
//                Map<?, ?> dmRow = (Map<?, ?>) dmItem;
//                Set<Object> allKeys = new HashSet<>();
//                allKeys.addAll(mysqlRow.keySet());
//                allKeys.addAll(dmRow.keySet());
//                for (Object key : allKeys) {
//                    Object mysqlValue = mysqlRow.get(key);
//                    Object dmValue = dmRow.get(key);
//                    if (!Objects.equals(mysqlValue, dmValue)) {
//                        diff.getDifferentValues().put(String.valueOf(key) + "_row" + i,
//                            new ly.dms.dm.entity.dto.FieldValueDiff(mysqlValue, dmValue));
//                    }
//                }
//            } else if (!Objects.equals(mysqlItem, dmItem)) {
//                diff.getDifferentValues().put("__row" + i,
//                    new ly.dms.dm.entity.dto.FieldValueDiff(mysqlItem, dmItem));
//            }
//        }
//        return diff;
//    }
//
//    private ExecutionResult executeMethod(String dataSource,
//                                          java.util.function.Supplier<?> method) {
//        ExecutionResult result = new ExecutionResult();
//        DynamicDataSourceContextHolder.push(dataSource);
//        MyJdbcTemplate.clearLastExecutedSql();
//        TransactionStatus transaction = null;
//        try {
//            DefaultTransactionDefinition def = new DefaultTransactionDefinition();
//            def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
//            transaction = transactionManager.getTransaction(def);
//        } catch (Exception ignored) {
//            transaction = null;
//        }
//        try {
//            result.result = method.get();
//        } catch (Exception e) {
//            result.error = e;
//        } finally {
//            result.sql = MyJdbcTemplate.getLastExecutedSql();
//            if (result.sql == null || result.sql.isEmpty()) {
//                result.sql = "(not captured)";
//            }
//            result.methodType = MyJdbcTemplate.getLastMethodType();
//            if (transaction != null) {
//                try {
//                    transactionManager.rollback(transaction);
//                } catch (Exception ignored) {
//                }
//            }
//            DynamicDataSourceContextHolder.poll();
//        }
//        if (result.sql == null || result.sql.isEmpty()) {
//            result.sql = "(not captured)";
//        }
//        return result;
//    }
//
//    private String buildErrorMessage(Exception mysqlError, Exception dmError) {
//        StringBuilder sb = new StringBuilder();
//        if (mysqlError != null) {
//            sb.append("MySQL: ").append(mysqlError.getMessage() != null ? mysqlError.getMessage() : mysqlError.getClass().getSimpleName());
//        }
//        if (dmError != null) {
//            if (sb.length() > 0) {
//                sb.append(" | ");
//            }
//            sb.append("DM: ").append(dmError.getMessage() != null ? dmError.getMessage() : dmError.getClass().getSimpleName());
//        }
//        return sb.toString();
//    }
//
//    private CompareReport createReport(Class<?> mysqlDaoClass, Class<?> dmDaoClass) {
//        String displayName = null;
//        if (mysqlDaoClass != null) {
//            displayName = normalizeDaoName(mysqlDaoClass.getSimpleName());
//        }
//        if ((displayName == null || displayName.isEmpty()) && dmDaoClass != null) {
//            displayName = normalizeDaoName(dmDaoClass.getSimpleName());
//        }
//        return new CompareReport(displayName);
//    }
//
//    private String normalizeDaoName(String daoClassName) {
//        String name = daoClassName;
//        if (name.startsWith("I") && name.length() > 1 && Character.isUpperCase(name.charAt(1))) {
//            name = name.substring(1);
//        }
//        if (name.endsWith("Mysql")) {
//            name = name.substring(0, name.length() - 5);
//        }
//        if (name.endsWith("DM")) {
//            name = name.substring(0, name.length() - 2);
//        }
//        if (name.endsWith("Mapper")) {
//            name = name.substring(0, name.length() - 6);
//        }
//        return name;
//    }
//
//    private void writeReport(CompareReport report) {
//        String fileName = generateReportFileName(report.displayName);
//        Path mapperDir = Paths.get("src", "test", "resources", "compare", report.displayName);
//        StringBuilder sb = new StringBuilder();
//
//        sb.append("=".repeat(80)).append("\n");
//        sb.append(report.displayName).append(" Compare Report\n");
//        sb.append("=".repeat(80)).append("\n");
//
//        sb.append("Total compared: ").append(report.totalCompared).append("\n");
//        sb.append("Success (no diff): ").append(report.totalCompared - report.diffCount - report.errorCount).append("\n");
//        sb.append("Diff count: ").append(report.diffCount).append("\n");
//        sb.append("Error count: ").append(report.errorCount).append("\n");
//        sb.append("=".repeat(80)).append("\n\n");
//
//        sb.append("=== SQL Execution Records (Parameters Merged) ===\n");
//        sb.append("Note: Records are sorted by priority: [ERROR] > [DIFF] > [SUCCESS]\n\n");
//
//        List<CompareRecord> sortedRecords = new ArrayList<>(report.records);
//        sortedRecords.sort((r1, r2) -> {
//            if (r1.hasError != r2.hasError) {
//                return r1.hasError ? -1 : 1;
//            }
//            if (r1.hasDiff != r2.hasDiff) {
//                return r1.hasDiff ? -1 : 1;
//            }
//            return 0;
//        });
//
//        for (CompareRecord record : sortedRecords) {
//            sb.append("-".repeat(80)).append("\n");
//            sb.append("Method: ").append(record.methodName).append(" [").append(record.methodType).append("]");
//            if (record.hasError) {
//                sb.append(" [ERROR]");
//            } else if (record.hasDiff) {
//                sb.append(" [DIFF]");
//            } else {
//                sb.append(" [SUCCESS]");
//            }
//            sb.append("\n");
//            sb.append("Parameters: ").append(record.params == null ? "No parameters" : record.params).append("\n");
//
//            if (record.hasError && record.errorMessage != null) {
//                sb.append("\n❌ Error Message: ").append(record.errorMessage).append("\n");
//            }
//
//            if ("QUERY".equals(record.methodType) && record.mysqlResult instanceof List && record.dmResult instanceof List) {
//                sb.append("\n");
//                sb.append("MySQL Result Size: ").append(((List<?>) record.mysqlResult).size()).append("\n");
//                sb.append("DM Result Size: ").append(((List<?>) record.dmResult).size()).append("\n");
//                sb.append("Diff Details: ").append(record.diffDetails != null ? record.diffDetails : "无差异").append("\n");
//            } else if ("MODIFY".equals(record.methodType)) {
//                sb.append("\n");
//                sb.append("MySQL Affected Rows: ").append(formatAffectedRows(record.mysqlResult)).append("\n");
//                sb.append("DM Affected Rows: ").append(formatAffectedRows(record.dmResult)).append("\n");
//                if (record.hasDiff) {
//                    sb.append("⚠️ Affected rows differ!\n");
//                }
//            }
//
//            sb.append("\n");
//            sb.append("MySQL SQL (Executable):\n");
//            sb.append(formatSqlForDisplay(record.mysqlSql)).append("\n\n");
//            sb.append("DM SQL (Executable):\n");
//            sb.append(formatSqlForDisplay(record.dmSql)).append("\n");
//            sb.append("-".repeat(80)).append("\n\n");
//        }
//
//        try {
//            Files.createDirectories(mapperDir);
//            Path path = mapperDir.resolve(fileName);
//            Files.write(path, sb.toString().getBytes(StandardCharsets.UTF_8));
//            System.out.println("Compare report written to: " + path.toAbsolutePath());
//        } catch (Exception e) {
//            System.err.println("Failed to write report: " + e.getMessage());
//        }
//    }
//
//    private String generateReportFileName(String displayName) {
//        if (displayName == null || displayName.isEmpty()) {
//            return "compareReport.txt";
//        }
//        String name = Character.toLowerCase(displayName.charAt(0)) + displayName.substring(1);
//        return name + "Compare.txt";
//    }
//
//    private String formatSqlForDisplay(String sql) {
//        if (sql == null || sql.isEmpty()) {
//            return "  (empty)";
//        }
//        if (sql.length() > 100) {
//            return "  " + sql.replace(" WHERE ", "\n  WHERE ")
//                .replace(" FROM ", "\n  FROM ")
//                .replace(" LEFT JOIN ", "\n  LEFT JOIN ")
//                .replace(" INNER JOIN ", "\n  INNER JOIN ")
//                .replace(" ORDER BY ", "\n  ORDER BY ")
//                .replace(" GROUP BY ", "\n  GROUP BY ")
//                .replace(" AND ", "\n    AND ")
//                .replace(" OR ", "\n    OR ");
//        }
//        return "  " + sql;
//    }
//
//    private String formatAffectedRows(Object result) {
//        if (result == null) {
//            return "N/A";
//        }
//        if (result instanceof Number) {
//            return result.toString();
//        }
//        if (result instanceof Boolean) {
//            return ((Boolean) result) ? "1" : "0";
//        }
//        return result.toString();
//    }
//
//    private boolean isAffectedRowsDifferent(Object mysqlResult, Object dmResult) {
//        Integer mysqlRows = normalizeAffectedRows(mysqlResult);
//        Integer dmRows = normalizeAffectedRows(dmResult);
//        if (mysqlRows == null || dmRows == null) {
//            return false;
//        }
//        return !mysqlRows.equals(dmRows);
//    }
//
//    private Integer normalizeAffectedRows(Object result) {
//        if (result == null) {
//            return null;
//        }
//        if (result instanceof Number) {
//            return ((Number) result).intValue();
//        }
//        if (result instanceof Boolean) {
//            return ((Boolean) result) ? 1 : 0;
//        }
//        return null;
//    }
//
//    private Method findMatchingMethod(Class<?> dmClass, Method mysqlMethod) {
//        try {
//            return dmClass.getMethod(mysqlMethod.getName(), mysqlMethod.getParameterTypes());
//        } catch (NoSuchMethodException e) {
//            return null;
//        }
//    }
//
//    private ExecutionResult unwrapExecutionResult(java.util.function.Supplier<?> supplier) {
//        Object value = supplier.get();
//        if (value instanceof ExecutionResult) {
//            return (ExecutionResult) value;
//        }
//        ExecutionResult result = new ExecutionResult();
//        result.result = value;
//        result.sql = "(not captured)";
//        return result;
//    }
//    private Object invokeMethod(Object bean, Method method, Object[] params) {
//        try {
//            return method.invoke(bean, params);
//        } catch (InvocationTargetException e) {
//            Throwable target = e.getTargetException();
//            if (target instanceof RuntimeException) {
//                throw (RuntimeException) target;
//            }
//            throw new RuntimeException(target);
//        } catch (Exception e) {
//            throw new RuntimeException(e);
//        }
//    }
//
//    private Map<String, MethodConfig> loadConfigs(Path paramsPath) {
//        if (paramsPath == null || !Files.exists(paramsPath)) {
//            return new HashMap<>();
//        }
//        try {
//            return objectMapper.readValue(paramsPath.toFile(), new TypeReference<Map<String, MethodConfig>>() {});
//        } catch (Exception e) {
//            System.err.println("Failed to read params config: " + paramsPath + ", error: " + e.getMessage());
//            return new HashMap<>();
//        }
//    }
//
//    private Path findParamsFile(Class<?> mysqlClass, Class<?> dmClass) {
//        Path baseDir = Paths.get("src", "test", "resources", "compare");
//        if (!Files.exists(baseDir)) {
//            return null;
//        }
//        List<String> candidates = new ArrayList<>();
//        if (dmClass != null) {
//            candidates.add(dmClass.getSimpleName() + ".json");
//        }
//        if (mysqlClass != null) {
//            candidates.add(mysqlClass.getSimpleName() + ".json");
//            String simple = mysqlClass.getSimpleName();
//            if (simple.endsWith("Mysql")) {
//                candidates.add(simple.substring(0, simple.length() - 5) + ".json");
//            }
//        }
//        try {
//            for (Path path : (Iterable<Path>) Files.walk(baseDir)::iterator) {
//                if (!Files.isRegularFile(path)) {
//                    continue;
//                }
//                String fileName = path.getFileName().toString();
//                for (String candidate : candidates) {
//                    if (candidate.equals(fileName)) {
//                        return path;
//                    }
//                }
//            }
//        } catch (Exception e) {
//            System.err.println("Failed to search params file: " + e.getMessage());
//        }
//        return null;
//    }
//
//    private Object[] buildParams(Method method, MethodConfig config) {
//        int paramCount = method.getParameterCount();
//        if (paramCount == 0) {
//            return new Object[0];
//        }
//
//        if (config == null || config.params == null || config.params.isEmpty()) {
//            if (paramCount == 1) {
//                Class<?> type = method.getParameterTypes()[0];
//                if (Map.class.isAssignableFrom(type)) {
//                    return new Object[]{new HashMap<>()};
//                }
//                if (List.class.isAssignableFrom(type)) {
//                    return new Object[]{new ArrayList<>()};
//                }
//            }
//            return null;
//        }
//
//        Class<?>[] paramTypes = method.getParameterTypes();
//        Parameter[] parameters = method.getParameters();
//
//        boolean allHaveParam = true;
//        for (Parameter p : parameters) {
//            if (!p.isAnnotationPresent(Param.class)) {
//                allHaveParam = false;
//                break;
//            }
//        }
//
//        if (paramCount > 1 && allHaveParam && config.params.size() == 1 && config.params.get(0) instanceof Map) {
//            Map<?, ?> map = (Map<?, ?>) config.params.get(0);
//            Object[] result = new Object[paramCount];
//            for (int i = 0; i < paramCount; i++) {
//                String paramName = parameters[i].getAnnotation(Param.class).value();
//                Object value = map.get(paramName);
//                result[i] = coerceParam(paramTypes[i], value);
//            }
//            return result;
//        }
//
//        if (paramCount == 1 && config.params.size() == 1) {
//            return new Object[]{coerceParam(paramTypes[0], config.params.get(0))};
//        }
//        if (paramCount == 1 && config.params.size() > 1) {
//            return new Object[]{coerceParam(paramTypes[0], config.params.get(0))};
//        }
//
//        if (config.params.size() == paramCount) {
//            Object[] params = new Object[paramCount];
//            for (int i = 0; i < paramCount; i++) {
//                params[i] = coerceParam(paramTypes[i], config.params.get(i));
//            }
//            return params;
//        }
//
//        return null;
//    }
//
//    private Object buildParamsDisplay(Method method, Object[] params, MethodConfig config) {
//        if (params == null || params.length == 0) {
//            return null;
//        }
//        if (config != null && config.params != null && config.params.size() == 1 && config.params.get(0) instanceof Map) {
//            return config.params.get(0);
//        }
//        Parameter[] parameters = method.getParameters();
//        boolean allHaveParam = true;
//        for (Parameter p : parameters) {
//            if (!p.isAnnotationPresent(Param.class)) {
//                allHaveParam = false;
//                break;
//            }
//        }
//        if (allHaveParam && params.length == parameters.length) {
//            Map<String, Object> map = new LinkedHashMap<>();
//            for (int i = 0; i < params.length; i++) {
//                map.put(parameters[i].getAnnotation(Param.class).value(), params[i]);
//            }
//            return map;
//        }
//        return Arrays.toString(params);
//    }
//
//    private Object coerceParam(Class<?> targetType, Object value) {
//        if (value == null) {
//            return null;
//        }
//        if (List.class.isAssignableFrom(targetType)) {
//            if (value instanceof List) {
//                return value;
//            }
//            // tolerate bad JSON values by wrapping or defaulting
//            List<Object> list = new ArrayList<>();
//            if (value instanceof Map) {
//                list.add(value);
//            }
//            return list;
//        }
//        if (Map.class.isAssignableFrom(targetType)) {
//            if (value instanceof Map) {
//                return value;
//            }
//            return new LinkedHashMap<>();
//        }
//        if (targetType.isAssignableFrom(value.getClass())) {
//            return value;
//        }
//        if (targetType == String.class) {
//            return value.toString();
//        }
//        if (targetType == Integer.class || targetType == int.class) {
//            return Integer.parseInt(value.toString());
//        }
//        if (targetType == Long.class || targetType == long.class) {
//            return Long.parseLong(value.toString());
//        }
//        if (targetType == Boolean.class || targetType == boolean.class) {
//            return Boolean.parseBoolean(value.toString());
//        }
//        return objectMapper.convertValue(value, targetType);
//    }
//
//    private Object[] deepCopyParams(Object[] params) {
//        if (params == null) {
//            return null;
//        }
//        Object[] copied = new Object[params.length];
//        for (int i = 0; i < params.length; i++) {
//            copied[i] = deepCopyValue(params[i]);
//        }
//        return copied;
//    }
//
//    private Object deepCopyValue(Object value) {
//        if (value == null) {
//            return null;
//        }
//        if (value instanceof String || value instanceof Number || value instanceof Boolean || value instanceof Character || value instanceof Enum<?>) {
//            return value;
//        }
//        if (value instanceof Date) {
//            return new Date(((Date) value).getTime());
//        }
//        if (value instanceof Map<?, ?>) {
//            Map<Object, Object> copied = new LinkedHashMap<>();
//            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
//                copied.put(entry.getKey(), deepCopyValue(entry.getValue()));
//            }
//            return copied;
//        }
//        if (value instanceof List<?>) {
//            List<Object> copied = new ArrayList<>();
//            for (Object item : (List<?>) value) {
//                copied.add(deepCopyValue(item));
//            }
//            return copied;
//        }
//        if (value instanceof Set<?>) {
//            Set<Object> copied = new LinkedHashSet<>();
//            for (Object item : (Set<?>) value) {
//                copied.add(deepCopyValue(item));
//            }
//            return copied;
//        }
//        Class<?> clazz = value.getClass();
//        if (clazz.isArray()) {
//            int length = Array.getLength(value);
//            Object copied = Array.newInstance(clazz.getComponentType(), length);
//            for (int i = 0; i < length; i++) {
//                Array.set(copied, i, deepCopyValue(Array.get(value, i)));
//            }
//            return copied;
//        }
//        try {
//            return objectMapper.convertValue(value, clazz);
//        } catch (IllegalArgumentException e) {
//            return value;
//        }
//    }
//
//    private static class ExecutionResult {
//        Object result;
//        String sql;
//        Exception error;
//        String methodType;
//    }
//
//    private static class CompareReport {
//        final String displayName;
//        final List<CompareRecord> records = new ArrayList<>();
//        int totalCompared;
//        int diffCount;
//        int errorCount;
//
//        CompareReport(String displayName) {
//            this.displayName = displayName;
//        }
//
//        void addRecord(CompareRecord record) {
//            records.add(record);
//            totalCompared++;
//            if (record.hasDiff) {
//                diffCount++;
//            }
//            if (record.hasError) {
//                errorCount++;
//            }
//        }
//    }
//
//    private static class CompareRecord {
//        final String methodName;
//        final String methodType;
//        final Object params;
//        final String mysqlSql;
//        final String dmSql;
//        final Object mysqlResult;
//        final Object dmResult;
//        final boolean hasError;
//        final boolean hasDiff;
//        final String errorMessage;
//        final String diffDetails;
//
//        CompareRecord(String methodName,
//                      String methodType,
//                      Object params,
//                      String mysqlSql,
//                      String dmSql,
//                      Object mysqlResult,
//                      Object dmResult,
//                      boolean hasError,
//                      boolean hasDiff,
//                      String errorMessage,
//                      String diffDetails) {
//            this.methodName = methodName;
//            this.methodType = methodType;
//            this.params = params;
//            this.mysqlSql = mysqlSql;
//            this.dmSql = dmSql;
//            this.mysqlResult = mysqlResult;
//            this.dmResult = dmResult;
//            this.hasError = hasError;
//            this.hasDiff = hasDiff;
//            this.errorMessage = errorMessage;
//            this.diffDetails = diffDetails;
//        }
//    }
//
//    private static class MethodConfig {
//        public String matchField;
//        public List<Object> params;
//    }
//}
