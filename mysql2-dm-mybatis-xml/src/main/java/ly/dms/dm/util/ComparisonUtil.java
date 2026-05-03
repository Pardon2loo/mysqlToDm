package ly.dms.dm.util;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ly.dms.dm.entity.dto.FieldValueDiff;
import ly.dms.dm.entity.dto.QueryResultDiff;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.PlatformTransactionManager;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;

import java.io.InputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;

@Service
public class ComparisonUtil {
    private static final String MAPPER_LIST_PATH = "compare/mappers.json";
    private static final String PARAMS_DIR = "compare";

    private final ApplicationContext applicationContext;
    private final PlatformTransactionManager transactionManager;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
            .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private SqlSessionFactory sqlSessionFactory;

    public ComparisonUtil(ApplicationContext applicationContext, PlatformTransactionManager transactionManager) {
        this.applicationContext = applicationContext;
        this.transactionManager = transactionManager;
        
        // 获取 SqlSessionFactory（用于判断 SQL 类型）
        try {
            this.sqlSessionFactory = applicationContext.getBean(SqlSessionFactory.class);
        } catch (Exception e) {
            System.err.println("Warning: Failed to get SqlSessionFactory: " + e.getMessage());
        }
    }

    public List<QueryResultDiff> compareAllMethods(String mysqlMapperStr) {
        List<MapperPair> mapperPairs = loadMapperPairs();
        List<QueryResultDiff> allDiffs = new ArrayList<>();
        if (StrUtil.isNotBlank(mysqlMapperStr)) {
            MapperPair mapperPair = mapperPairs.stream()
                    .filter(item -> Objects
                            .equals(mysqlMapperStr, item.mysqlMapper)).findFirst().get();
            mapperPairs = List.of(mapperPair);
        }

        for (MapperPair pair : mapperPairs) {
            // 每个 Mapper 独立生成报告
            List<QueryResultDiff> diffs = new ArrayList<>();
            List<MethodError> errors = new ArrayList<>();
            List<SqlExecutionRecord> sqlRecords = new ArrayList<>();
            int totalCompared = 0;  // 统计总对比数

            Class<?> mysqlClass = resolveMapperClass(pair.mysqlMapper);
            Class<?> dmClass = resolveMapperClass(pair.dmMapper);
            if (mysqlClass == null || dmClass == null) {
                errors.add(new MethodError(pair.mysqlMapper + "/" + pair.dmMapper, 
                    new IllegalStateException("Mapper class not found"), null, null, null));
                writeReport(diffs, errors, sqlRecords, totalCompared, mysqlClass != null ? mysqlClass.getSimpleName() : "Unknown");
                continue;
            }
            Object mysqlBean = applicationContext.getBean(mysqlClass);
            Object dmBean = applicationContext.getBean(dmClass);

            String paramsFile = pair.paramsFile != null && !pair.paramsFile.isEmpty()
                    ? pair.paramsFile
                    : mysqlClass.getSimpleName() + ".json";
            Map<String, MethodConfig> configs = loadConfigs(paramsFile);
            XmlInfo xmlInfo = loadXmlInfo(mysqlClass.getSimpleName());
            
            // 查找 MySQL 和 DM 的 XML 文件路径
            Path mysqlXmlPath = findXmlPath(mysqlClass.getSimpleName(), "mysql");
            Path dmXmlPath = findXmlPath(dmClass.getSimpleName(), "dm");

            Method[] methods = mysqlClass.getMethods();
            for (Method method : methods) {
                // 跳过 Object 和 BaseMapper 的方法（不参与对比）
                if (method.getDeclaringClass() == Object.class ||
                    "com.baomidou.mybatisplus.core.mapper.BaseMapper".equals(method.getDeclaringClass().getName())) {
                    continue;
                }
                boolean isQuery = isQueryMethod(method);
                boolean isModify = isModifyMethod(method);
                
                // 只处理查询或增删改操作
                if (!isQuery && !isModify) {
                    continue;
                }

                MethodConfig config = configs.get(method.getName());
                Object[] params = buildParams(method, config, xmlInfo);
                if (params == null) {
                    continue;
                }

                totalCompared++;  // 计数：准备对比的方法
                
                String paramsStr = formatParams(params);
                String mysqlSql = "Not executed";
                String dmSql = "Not executed";
                String methodType = isQuery ? "QUERY" : "MODIFY";
                
                // 为增删改操作准备事务
                TransactionStatus mysqlTransaction = null;
                TransactionStatus dmTransaction = null;
                
                try {
                    Method dmMethod = findMatchingMethod(dmClass, method);
                    if (dmMethod == null) {
                        String errorMsg = "Method not found in DM mapper";
                        errors.add(new MethodError(dmClass.getSimpleName() + "." + method.getName(), 
                            new IllegalStateException(errorMsg), mysqlSql, dmSql, paramsStr));
                        sqlRecords.add(new SqlExecutionRecord(method.getName(), mysqlSql, dmSql, paramsStr, 
                            true, false, errorMsg, null, methodType));
                        continue;
                    }
                    
                    Object mysqlResult = null;
                    Object dmResult = null;
                    String mysqlError = null;
                    String dmError = null;
                    
                    // 如果是增删改操作，开启事务（用于回滚）
                    if (isModify) {
                        try {
                            DefaultTransactionDefinition def = new DefaultTransactionDefinition();
                            def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                            DynamicDataSourceContextHolder.push("master");
                            mysqlTransaction = transactionManager.getTransaction(def);
                        } catch (Exception e) {
                            System.err.println("Warning: Failed to start MySQL transaction: " + e.getMessage());
                        }
                    }
                    
                    // 执行 MySQL 操作，并捕获实际执行的 SQL
                    SqlInterceptor.setDataSource("mysql");
                    SqlInterceptor.clearLastExecutedSql();
                    try {
                        mysqlResult = method.invoke(mysqlBean, params);
                        mysqlSql = SqlInterceptor.getLastExecutedSql();
                        if (mysqlSql == null || mysqlSql.isEmpty()) {
                            mysqlSql = "SQL not captured (check interceptor configuration)";
                        }
                    } catch (Exception e) {
                        // 捕获 MySQL 执行错误
                        mysqlSql = SqlInterceptor.getLastExecutedSql();
                        if (mysqlSql == null || mysqlSql.isEmpty()) {
                            mysqlSql = "Not executed";
                        }
                        
                        // 处理 InvocationTargetException（反射调用抛出的异常）
                        Throwable actualException = e;
                        if (e instanceof java.lang.reflect.InvocationTargetException) {
                            Throwable target = ((java.lang.reflect.InvocationTargetException) e).getTargetException();
                            if (target != null) {
                                actualException = target;
                            }
                        }
                        
                        mysqlError = actualException.getMessage();
                        if (mysqlError == null) {
                            mysqlError = actualException.getClass().getSimpleName();
                        }
                        
                        Throwable cause = actualException.getCause();
                        if (cause != null && cause.getMessage() != null) {
                            mysqlError = mysqlError + "\n   Cause: " + cause.getMessage();
                        }
                    } finally {
                        // 如果是增删改操作，立即回滚事务
                        if (isModify && mysqlTransaction != null) {
                            try {
                                transactionManager.rollback(mysqlTransaction);
                                System.out.println("  ✓ MySQL transaction rolled back: " + method.getName());
                            } catch (Exception e) {
                                System.err.println("Warning: Failed to rollback MySQL transaction: " + e.getMessage());
                            }
                        }
                        if (isModify) {
                            DynamicDataSourceContextHolder.poll();
                        }
                    }
                    
                    // 如果是增删改操作，为 DM 开启事务
                    if (isModify) {
                        try {
                            DefaultTransactionDefinition def = new DefaultTransactionDefinition();
                            def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                            DynamicDataSourceContextHolder.push("slave");
                            dmTransaction = transactionManager.getTransaction(def);
                        } catch (Exception e) {
                            System.err.println("Warning: Failed to start DM transaction: " + e.getMessage());
                        }
                    }
                    
                    // 执行 DM 操作，并捕获实际执行的 SQL
                    SqlInterceptor.setDataSource("dm");
                    SqlInterceptor.clearLastExecutedSql();
                    try {
                        dmResult = dmMethod.invoke(dmBean, params);
                        dmSql = SqlInterceptor.getLastExecutedSql();
                        if (dmSql == null || dmSql.isEmpty()) {
                            dmSql = "SQL not captured (check interceptor configuration)";
                        }
                    } catch (Exception e) {
                        // 捕获 DM 执行错误
                        dmSql = SqlInterceptor.getLastExecutedSql();
                        if (dmSql == null || dmSql.isEmpty()) {
                            dmSql = "Not executed";
                        }
                        
                        // 处理 InvocationTargetException（反射调用抛出的异常）
                        Throwable actualException = e;
                        if (e instanceof java.lang.reflect.InvocationTargetException) {
                            Throwable target = ((java.lang.reflect.InvocationTargetException) e).getTargetException();
                            if (target != null) {
                                actualException = target;
                            }
                        }
                        
                        dmError = actualException.getMessage();
                        if (dmError == null) {
                            dmError = actualException.getClass().getSimpleName();
                        }
                        
                        Throwable cause = actualException.getCause();
                        if (cause != null && cause.getMessage() != null) {
                            dmError = dmError + "\n   Cause: " + cause.getMessage();
                        }
                    } finally {
                        // 如果是增删改操作，立即回滚事务
                        if (isModify && dmTransaction != null) {
                            try {
                                transactionManager.rollback(dmTransaction);
                                System.out.println("  ✓ DM transaction rolled back: " + method.getName());
                            } catch (Exception e) {
                                System.err.println("Warning: Failed to rollback DM transaction: " + e.getMessage());
                            }
                        }
                        if (isModify) {
                            DynamicDataSourceContextHolder.poll();
                        }
                    }

                    // 对比结果
                    boolean hasDiff = false;
                    boolean hasError = (mysqlError != null || dmError != null);
                    
                    if (!hasError && isQuery) {
                        // 查询操作：对比结果集
                        QueryResultDiff diff = compareResults(method.getName(),
                                mysqlClass.getSimpleName() + " vs " + dmClass.getSimpleName(),
                                mysqlResult, dmResult, config);
                        hasDiff = diff.hasDifferences();
                        if (hasDiff) {
                            diffs.add(diff);
                        }
                    } else {
                        // 增删改操作：仅记录 SQL，不对比结果（因为已回滚）
                        // 标记为成功（SQL 语法正确）
                        hasDiff = false;
                    }
                    
                    sqlRecords.add(new SqlExecutionRecord(method.getName(), mysqlSql, dmSql, paramsStr, 
                        hasError, hasDiff, null, null, methodType, mysqlResult, dmResult, mysqlError, dmError));
                } catch (Exception e) {
                    String errorMsg = e.getMessage();
                    String errorCause = null;
                    Throwable cause = e.getCause();
                    if (cause != null) {
                        errorCause = cause.getMessage();
                    }
                    
                    // 发生异常时，尝试回滚事务
                    if (isModify) {
                        if (mysqlTransaction != null) {
                            try {
                                transactionManager.rollback(mysqlTransaction);
                            } catch (Exception ex) {
                                // Ignore rollback exception
                            }
                        }
                        if (dmTransaction != null) {
                            try {
                                transactionManager.rollback(dmTransaction);
                            } catch (Exception ex) {
                                // Ignore rollback exception
                            }
                        }
                    }
                    
                    errors.add(new MethodError(mysqlClass.getSimpleName() + "." + method.getName(), 
                        e, mysqlSql, dmSql, paramsStr));
                    sqlRecords.add(new SqlExecutionRecord(method.getName(), mysqlSql, dmSql, paramsStr, 
                        true, false, errorMsg, errorCause, methodType));
                    System.err.println("Compare failed: " + method.getName() + ", error: " + e.getMessage());
                    e.printStackTrace();
                } finally {
                    SqlInterceptor.clearLastExecutedSql();
                }
            }
            
            // 为当前 Mapper 生成报告
            writeReport(diffs, errors, sqlRecords, totalCompared, mysqlClass.getSimpleName());
            allDiffs.addAll(diffs);
        }

        return allDiffs;
    }


    private boolean isQueryMethod(Method method) {
        // 优先通过 MyBatis 的 MappedStatement 判断 SQL 类型
        if (sqlSessionFactory != null) {
            try {
                String statementId = method.getDeclaringClass().getName() + "." + method.getName();
                MappedStatement mappedStatement = sqlSessionFactory.getConfiguration().getMappedStatement(statementId);
                SqlCommandType sqlCommandType = mappedStatement.getSqlCommandType();
                return sqlCommandType == SqlCommandType.SELECT;
            } catch (Exception e) {
                // 如果找不到 MappedStatement，回退到返回值判断
                System.err.println("Warning: Failed to get MappedStatement for " + method.getName() + ", fallback to return type check");
            }
        }
        
        // 回退方案：通过返回值类型判断（不够准确，但兼容旧逻辑）
        Class<?> returnType = method.getReturnType();
        return List.class.isAssignableFrom(returnType) || 
               Map.class.isAssignableFrom(returnType) ||
               // 基本类型也可能是查询（如 COUNT 返回 int/Integer）
               // 但无法区分查询和增删改，所以默认当作查询处理
               (!returnType.equals(void.class) && !returnType.equals(Void.class));
    }
    
    private boolean isModifyMethod(Method method) {
        // 优先通过 MyBatis 的 MappedStatement 判断 SQL 类型
        if (sqlSessionFactory != null) {
            try {
                String statementId = method.getDeclaringClass().getName() + "." + method.getName();
                MappedStatement mappedStatement = sqlSessionFactory.getConfiguration().getMappedStatement(statementId);
                SqlCommandType sqlCommandType = mappedStatement.getSqlCommandType();
                return sqlCommandType == SqlCommandType.INSERT 
                    || sqlCommandType == SqlCommandType.UPDATE 
                    || sqlCommandType == SqlCommandType.DELETE;
            } catch (Exception e) {
                // 如果找不到 MappedStatement，回退到返回值判断
                System.err.println("Warning: Failed to get MappedStatement for " + method.getName() + ", fallback to return type check");
            }
        }
        
        // 回退方案：通过返回值类型判断（不够准确，但兼容旧逻辑）
        Class<?> returnType = method.getReturnType();
        return returnType.equals(int.class) 
                || returnType.equals(Integer.class)
                || returnType.equals(long.class)
                || returnType.equals(Long.class)
                || returnType.equals(boolean.class)
                || returnType.equals(Boolean.class)
                || returnType.equals(void.class)
                || returnType.equals(Void.class);
    }
    
    /**
     * 对比增删改操作的结果（影响行数）
     * @return true 如果结果相同
     */
    private boolean compareModifyResults(Object mysqlResult, Object dmResult) {
        // 处理 null 情况
        if (mysqlResult == null && dmResult == null) {
            return true;
        }
        if (mysqlResult == null || dmResult == null) {
            return false;
        }
        
        // 转换为数字进行对比
        long mysqlCount = convertToLong(mysqlResult);
        long dmCount = convertToLong(dmResult);
        
        return mysqlCount == dmCount;
    }
    
    private long convertToLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? 1L : 0L;
        }
        return 0L;
    }

    private Object[] buildParams(Method method, MethodConfig config, XmlInfo xmlInfo) {
        int paramCount = method.getParameterCount();
        if (paramCount == 0) {
            return new Object[0];
        }

        Class<?>[] paramTypes = method.getParameterTypes();
        Parameter[] parameters = method.getParameters();
        List<Integer> configurableParamIndexes = new ArrayList<>();
        for (int i = 0; i < paramCount; i++) {
            if (!isAutoFilledParam(paramTypes[i])) {
                configurableParamIndexes.add(i);
            }
        }

        if (config == null || config.params == null || config.params.isEmpty()) {
            if (configurableParamIndexes.size() <= 1) {
                Object[] defaults = new Object[paramCount];
                for (int i = 0; i < paramCount; i++) {
                    defaults[i] = defaultValueForParameter(paramTypes[i], xmlInfo);
                }
                return defaults;
            }
            return null;
        }

        Object[] params = new Object[paramCount];
        for (int i = 0; i < paramCount; i++) {
            if (isAutoFilledParam(paramTypes[i])) {
                params[i] = defaultValueForParameter(paramTypes[i], xmlInfo);
            }
        }
        
        // 检查是否所有参数都有 @Param 注解（MyBatis 多参数封装模式）
        boolean allHaveParamAnnotation = true;
        for (int index : configurableParamIndexes) {
            if (!parameters[index].isAnnotationPresent(Param.class)) {
                allHaveParamAnnotation = false;
                break;
            }
        }
        
        // MyBatis 多参数封装模式：多个 @Param 参数会被封装成 1 个 Map
        if (configurableParamIndexes.size() > 0 && allHaveParamAnnotation && config.params.size() == 1) {
            // JSON 中是 1 个 Map 对象，包含所有参数
            Object paramMap = config.params.get(0);
            
            System.out.println("  → 检测到 MyBatis 多参数封装模式：" + method.getName());
            if (paramMap instanceof Map) {
                System.out.println("     参数数量：" + paramCount + "，JSON Map 大小：" + ((Map<?, ?>) paramMap).size());
            }
            
            // 动态替换 ID 字段
            paramMap = replaceIdWithUUID(paramMap, parameters[configurableParamIndexes.get(0)]);
            
            // 关键修复：需要从 Map 中按 @Param 注解的顺序提取值
            // 反射调用时需要传递实际的参数数量，而不是 1 个 Map
            if (paramMap instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) paramMap;
                Object[] result = Arrays.copyOf(params, params.length);
                
                for (int index : configurableParamIndexes) {
                    // 获取 @Param 注解的值（参数名）
                    String paramName = parameters[index].getAnnotation(Param.class).value();
                    // 从 Map 中获取对应的值
                    Object value = map.get(paramName);
                    if (value == null && configurableParamIndexes.size() == 1 && !map.containsKey(paramName)) {
                        value = map;
                    }
                    // 进行类型转换
                    result[index] = coerceParam(paramTypes[index], value);
                }
                
                System.out.println("     提取参数值：" + java.util.Arrays.toString(result));
                return result;
            }
            
            // 如果不是 Map，回退到原逻辑
            Object[] result = Arrays.copyOf(params, params.length);
            int paramIndex = configurableParamIndexes.get(0);
            result[paramIndex] = coerceParam(paramTypes[paramIndex], paramMap);
            return result;
        }
        
        // 标准模式：参数数量必须匹配
        if (config.params.size() != configurableParamIndexes.size()) {
            return null;
        }
        
        for (int i = 0; i < configurableParamIndexes.size(); i++) {
            int paramIndex = configurableParamIndexes.get(i);
            Object configParam = config.params.get(i);
            
            // 检查参数是否有 @Param 注解，以及 JSON 的结构
            // 如果有 @Param 注解，且配置参数是 Map，且只有一个键
            // 这种情况通常是 {"dto": {...}} 或 {"list": [...]} 格式
            // 需要提取内层的值进行类型转换
            if (parameters[paramIndex].isAnnotationPresent(Param.class) && configParam instanceof Map) {
                Map<?, ?> configMap = (Map<?, ?>) configParam;
                if (configMap.size() == 1) {
                    // 提取唯一的值
                    Object innerValue = configMap.values().iterator().next();
                    // 使用内层值进行类型转换
                    configParam = innerValue;
                }
            }
            
            // 动态替换 ID 类型参数为新的 UUID（避免主键冲突）
            configParam = replaceIdWithUUID(configParam, parameters[paramIndex]);
            
            // 按照原有逻辑处理（包括 DTO 对象转换）
            // JSON 配置文件中已经有正确的类型，直接使用
            params[paramIndex] = coerceParam(paramTypes[paramIndex], configParam);
        }
        return params;
    }

    private boolean isAutoFilledParam(Class<?> type) {
        return IPage.class.isAssignableFrom(type);
    }

    private Object defaultValueForParameter(Class<?> type, XmlInfo xmlInfo) {
        if (IPage.class.isAssignableFrom(type)) {
            Page<Object> page = new Page<>();
            page.setCurrent(1L);
            page.setSize(10L);
            return page;
        }
        return defaultValueForType(type, xmlInfo);
    }

    private Object defaultValueForType(Class<?> type, XmlInfo xmlInfo) {
        if (Map.class.isAssignableFrom(type)) {
            Map<String, Object> paramMap = new HashMap<>();
            if (xmlInfo != null) {
                // 第一步：添加所有参数，根据表结构生成智能默认值
                for (String key : xmlInfo.keys) {
                    if (!key.startsWith("item.")) {
                        paramMap.put(key, generateSmartDefaultValue(key));
                    }
                }
                // 第二步：强制覆盖集合类型的参数为数组（优先级更高）
                for (String collection : xmlInfo.collections) {
                    // 直接覆盖为数组，确保集合类型的优先级最高
                    paramMap.put(collection, Collections.singletonList(generateSmartDefaultValue(collection)));
                }
            }
            return paramMap;
        }
        if (List.class.isAssignableFrom(type)) {
            return new ArrayList<>();
        }
        if (String.class.equals(type)) {
            return "";
        }
        if (Integer.class.equals(type) || int.class.equals(type)) {
            return 0;
        }
        if (Long.class.equals(type) || long.class.equals(type)) {
            return 0L;
        }
        if (Boolean.class.equals(type) || boolean.class.equals(type)) {
            return false;
        }
        if (LocalDateTime.class.equals(type)) {
            return LocalDateTime.of(2024, 1, 1, 0, 0, 0);
        }
        if (LocalDate.class.equals(type)) {
            return LocalDate.of(2024, 1, 1);
        }
        if (java.util.Date.class.equals(type) || java.sql.Date.class.equals(type) || java.sql.Timestamp.class.equals(type)) {
            return parseDateString("2024-01-01 00:00:00");
        }
        return null;
    }

    /**
     * 根据参数名智能生成默认值
     * 返回类型为 Object，可以是 String、Integer、Double 等
     */
    private Object generateSmartDefaultValue(String paramName) {
        String lowerName = paramName.toLowerCase();
        
        // ID 类型 - 返回数字
        if (lowerName.endsWith("id")) {
            return 1;
        }
        
        // 金额、价格、费用类型 - 返回数字（DECIMAL 类型，优先级要高）
        if (lowerName.contains("amount") || lowerName.contains("price") 
            || lowerName.contains("money") || lowerName.contains("fee")
            || lowerName.contains("cost") || lowerName.contains("pay")
            || lowerName.contains("charge") || lowerName.contains("sum")
            || lowerName.contains("total") || lowerName.contains("balance")) {
            return 100.50;  // 返回 Double，支持 DECIMAL
        }
        
        // 里程、工时、小时类型 - 返回数字
        if (lowerName.contains("mileage") || lowerName.contains("kilometer")
            || lowerName.contains("labor") || lowerName.contains("hour")
            || lowerName.contains("worktime") || lowerName.contains("distance")) {
            return 50.5;  // 返回 Double
        }
        
        // 数量类型 - 返回整数
        if (lowerName.contains("count") || lowerName.contains("num") 
            || lowerName.contains("quantity") || lowerName.contains("qty")
            || lowerName.contains("number")) {
            return 10;
        }
        
        // 比率、百分比类型 - 返回小数
        if (lowerName.contains("rate") || lowerName.contains("ratio")
            || lowerName.contains("percent") || lowerName.contains("discount")) {
            return 0.15;  // 15%
        }
        
        // 代码类型 - 返回字符串
        if (lowerName.contains("code")) {
            return "CODE001";
        }
        
        // 日期类型 - 返回字符串
        if (lowerName.contains("datetime") || lowerName.contains("timestamp")) {
            if (lowerName.contains("end")) {
                return "2024-12-31 23:59:59";
            }
            return "2024-01-01 00:00:00";
        }
        if (lowerName.contains("date")) {
            if (lowerName.contains("start") || lowerName.contains("begin")) {
                return "2024-01-01";
            }
            if (lowerName.contains("end")) {
                return "2024-12-31";
            }
            return "2024-01-01";
        }
        if (lowerName.contains("time")) {
            if (lowerName.contains("end")) {
                return "2024-12-31 23:59:59";
            }
            return "2024-01-01 00:00:00";
        }
        
        // 状态类型 - 返回字符串
        if (lowerName.contains("status") || lowerName.contains("type")) {
            return "01";
        }
        
        // VIN - 返回字符串
        if (lowerName.equalsIgnoreCase("vin")) {
            return "TEST_VIN";
        }
        
        // 名称类型 - 返回字符串
        if (lowerName.contains("name") || lowerName.contains("title")) {
            return "测试名称";
        }
        
        // 月份 - 返回字符串
        if (lowerName.contains("month")) {
            return "202401";
        }
        
        // 默认值 - 返回字符串
        return "TEST";
    }
    
    /**
     * 递归替换参数中的 ID 字段为新的 UUID（避免主键冲突）
     */
    private Object replaceIdWithUUID(Object param, Parameter parameter) {
        if (param == null) {
            return null;
        }
        
        // 获取参数名（通过 @Param 注解或参数名）
        String paramName = null;
        if (parameter.isAnnotationPresent(Param.class)) {
            paramName = parameter.getAnnotation(Param.class).value();
        } else {
            paramName = parameter.getName();
        }
        
        // 如果参数是 Map（常见的参数格式）
        if (param instanceof Map) {
            Map<String, Object> map = new java.util.LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) param).entrySet()) {
                String key = entry.getKey().toString();
                Object value = entry.getValue();
                
                // 检查是否是 ID 字段（主键）
                if (isIdField(key) && value instanceof String) {
                    // 生成新的 UUID
                    map.put(key, java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16));
                } else if (value instanceof Map || value instanceof List) {
                    // 递归处理嵌套对象
                    map.put(key, replaceIdInValue(value));
                } else {
                    map.put(key, value);
                }
            }
            return map;
        } else if (param instanceof List) {
            // 如果参数是 List，递归处理每个元素
            List<Object> list = new java.util.ArrayList<>();
            for (Object item : (List<?>) param) {
                list.add(replaceIdInValue(item));
            }
            return list;
        }
        
        return param;
    }
    
    /**
     * 递归替换值中的 ID 字段
     */
    private Object replaceIdInValue(Object value) {
        if (value == null) {
            return null;
        }
        
        if (value instanceof Map) {
            Map<String, Object> map = new java.util.LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                String key = entry.getKey().toString();
                Object val = entry.getValue();
                
                if (isIdField(key) && val instanceof String) {
                    map.put(key, java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16));
                } else if (val instanceof Map || val instanceof List) {
                    map.put(key, replaceIdInValue(val));
                } else {
                    map.put(key, val);
                }
            }
            return map;
        } else if (value instanceof List) {
            List<Object> list = new java.util.ArrayList<>();
            for (Object item : (List<?>) value) {
                list.add(replaceIdInValue(item));
            }
            return list;
        }
        
        return value;
    }
    
    /**
     * 判断字段名是否是 ID 类型（主键）
     */
    private boolean isIdField(String fieldName) {
        if (fieldName == null) {
            return false;
        }
        String lower = fieldName.toLowerCase();
        // 只替换明确的主键候选字段，避免把业务字段（如 checkQwUserId、oemId、groupId、updateControlId）误改成 UUID。
        if ("id".equals(lower)) {
            return true;
        }
        return lower.equals("planid")
                || lower.equals("configid")
                || lower.equals("relationid")
                || lower.equals("reviewid")
                || lower.equals("msgid")
                || lower.equals("nodeid")
                || lower.equals("rfid")
                || lower.equals("attachmentid")
                || lower.equals("workgroupuserid");
    }
    
    private Object coerceParam(Class<?> targetType, Object value) {
        if (value == null) {
            return defaultValueForType(targetType, null);
        }
        
        // 处理 Map 类型参数
        if (Map.class.isAssignableFrom(targetType) && value instanceof Map) {
            Map<String, Object> map = new HashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                String key = String.valueOf(entry.getKey());
                Object v = entry.getValue();
                // 递归处理 Map 中的值，根据 key 名称智能生成默认值
                if ("__TODO__".equals(v) || (v instanceof String && ((String) v).contains("__TODO__"))) {
                    // 使用参数名智能生成默认值
                    map.put(key, generateSmartDefaultValue(key));
                } else {
                    map.put(key, replaceTodoWithDefault(v));
                }
            }
            return map;
        }
        
        // 处理 List 类型参数
        if (List.class.isAssignableFrom(targetType) && value instanceof List) {
            List<Object> list = new ArrayList<>();
            for (Object item : (List<?>) value) {
                list.add(replaceTodoWithDefault(item));
            }
            return list;
        }
        // List 目标但传入 Map：优先解包 {list:[...]} 这类结构
        if (List.class.isAssignableFrom(targetType) && value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            if (map.size() == 1) {
                Object inner = map.values().iterator().next();
                if (inner instanceof List) {
                    List<Object> list = new ArrayList<>();
                    for (Object item : (List<?>) inner) {
                        list.add(replaceTodoWithDefault(item));
                    }
                    return list;
                }
                return Collections.singletonList(replaceTodoWithDefault(inner));
            }
        }
        // List 目标但传入单个对象：自动包一层，避免 Map->List 反序列化错误
        if (List.class.isAssignableFrom(targetType) && !(value instanceof List)) {
            return Collections.singletonList(replaceTodoWithDefault(value));
        }
        
        // 处理自定义 DTO 对象：如果传入的是 Map，目标类型是自定义类，则转换为 DTO 对象
        if (value instanceof Map && !Map.class.isAssignableFrom(targetType) 
                && !isSimpleType(targetType)) {
            try {
                Map<?, ?> map = (Map<?, ?>) value;
                Object actualValue = value;
                
                // 如果 Map 只有一个键，且值也是 Map，则提取内层 Map
                // 这样可以处理 {"dto": {...}} 这种结构
                if (map.size() == 1) {
                    Object firstValue = map.values().iterator().next();
                    if (firstValue instanceof Map) {
                        actualValue = firstValue;
                    }
                }

                if (actualValue instanceof Map) {
                    actualValue = normalizeBeanSourceMap((Map<?, ?>) actualValue, targetType);
                }

                return objectMapper.convertValue(actualValue, targetType);
            } catch (Exception e) {
                System.err.println("Failed to convert Map to " + targetType.getSimpleName() + ": " + e.getMessage());
                return defaultValueForType(targetType, null);
            }
        }
        
        // 仅简单类型参数允许从 Map 中提取单值，DTO 参数禁止退化成第一个值
        if (value instanceof Map && !Map.class.isAssignableFrom(targetType) && isSimpleType(targetType)) {
            Map<?, ?> map = (Map<?, ?>) value;
            if (!map.isEmpty()) {
                value = map.values().iterator().next();
            }
        }
        
        // 替换 __TODO__ 为类型对应的默认值
        value = replaceTodoWithDefault(value, targetType);
        
        if (LocalDateTime.class.equals(targetType)) {
            if (value instanceof LocalDateTime) {
                return value;
            }
            if (value instanceof String) {
                LocalDateTime parsed = parseLocalDateTimeString((String) value);
                if (parsed != null) {
                    return parsed;
                }
            }
            return null;
        }
        if (LocalDate.class.equals(targetType)) {
            if (value instanceof LocalDate) {
                return value;
            }
            if (value instanceof String) {
                LocalDate parsed = parseLocalDateString((String) value);
                if (parsed != null) {
                    return parsed;
                }
            }
            return null;
        }
        if (String.class.equals(targetType)) {
            return value == null ? "" : String.valueOf(value);
        }
        if (java.util.Date.class.equals(targetType)) {
            if (value instanceof java.util.Date) {
                return value;
            }
            if (value instanceof Number) {
                return new java.util.Date(((Number) value).longValue());
            }
            if (value instanceof String) {
                java.util.Date parsed = parseDateString((String) value);
                if (parsed != null) {
                    return parsed;
                }
            }
            return null;
        }
        if ((Integer.class.equals(targetType) || int.class.equals(targetType))) {
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }
            return 0;
        }
        if ((Long.class.equals(targetType) || long.class.equals(targetType))) {
            if (value instanceof Number) {
                return ((Number) value).longValue();
            }
            return 0L;
        }
        if ((Boolean.class.equals(targetType) || boolean.class.equals(targetType))) {
            if (value instanceof Boolean) {
                return value;
            }
            return false;
        }
        return value;
    }

    private Map<String, Object> normalizeBeanSourceMap(Map<?, ?> sourceMap, Class<?> targetType) {
        Map<String, Object> normalized = new HashMap<>();
        for (Map.Entry<?, ?> entry : sourceMap.entrySet()) {
            String key = normalizeMyBatisKey(String.valueOf(entry.getKey()));
            if (key.isEmpty()) {
                continue;
            }
            normalized.put(key, normalizeFieldValue(key, entry.getValue(), targetType));
        }
        return normalized;
    }

    private Object normalizeFieldValue(String fieldName, Object rawValue, Class<?> targetType) {
        Object value = replaceTodoWithDefault(rawValue);
        Field field = findField(targetType, fieldName);
        if (field == null || value == null) {
            return value;
        }

        Class<?> fieldType = field.getType();
        if (String.class.equals(fieldType) && value instanceof List) {
            List<?> list = (List<?>) value;
            if (list.isEmpty()) {
                return "";
            }
            if (list.size() == 1) {
                Object first = list.get(0);
                return first == null ? "" : String.valueOf(first);
            }
            List<String> parts = new ArrayList<>();
            for (Object item : list) {
                if (item != null) {
                    parts.add(String.valueOf(item));
                }
            }
            return String.join(",", parts);
        }
        if (LocalDateTime.class.equals(fieldType) && value instanceof String) {
            LocalDateTime parsed = parseLocalDateTimeString((String) value);
            return parsed != null ? parsed : value;
        }
        if (LocalDate.class.equals(fieldType) && value instanceof String) {
            LocalDate parsed = parseLocalDateString((String) value);
            return parsed != null ? parsed : value;
        }
        if ((Long.class.equals(fieldType) || long.class.equals(fieldType)) && value instanceof String) {
            try {
                return Long.parseLong(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if ((Integer.class.equals(fieldType) || int.class.equals(fieldType)) && value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if ((Boolean.class.equals(fieldType) || boolean.class.equals(fieldType)) && value instanceof String) {
            return Boolean.parseBoolean(((String) value).trim());
        }
        return value;
    }

    private Field findField(Class<?> type, String fieldName) {
        Class<?> current = type;
        while (current != null && !Object.class.equals(current)) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
    
    /**
     * 判断是否为简单类型（基本类型、包装类、String、Date 等）
     */
    private boolean isSimpleType(Class<?> type) {
        return type.isPrimitive()
                || type.equals(String.class)
                || type.equals(Integer.class)
                || type.equals(Long.class)
                || type.equals(Double.class)
                || type.equals(Float.class)
                || type.equals(Boolean.class)
                || type.equals(Byte.class)
                || type.equals(Short.class)
                || type.equals(Character.class)
                || type.equals(java.util.Date.class)
                || type.equals(java.sql.Date.class)
                || type.equals(java.sql.Timestamp.class)
                || type.equals(java.math.BigDecimal.class)
                || type.equals(java.math.BigInteger.class)
                || type.isEnum();
    }
    
    /**
     * 将 __TODO__ 替换为通用默认值
     */
    private Object replaceTodoWithDefault(Object value) {
        if ("__TODO__".equals(value)) {
            return "";  // 默认返回空字符串
        }
        if (value instanceof String && ((String) value).contains("__TODO__")) {
            return "";
        }
        return value;
    }
    
    /**
     * 将 __TODO__ 替换为类型对应的默认值
     */
    private Object replaceTodoWithDefault(Object value, Class<?> targetType) {
        if (!"__TODO__".equals(value)) {
            return value;
        }
        
        // 根据目标类型返回合适的默认值
        if (String.class.equals(targetType)) {
            return "TEST_DATA";  // 字符串给一个测试值
        }
        if (Integer.class.equals(targetType) || int.class.equals(targetType)) {
            return 1;
        }
        if (Long.class.equals(targetType) || long.class.equals(targetType)) {
            return 1L;
        }
        if (Boolean.class.equals(targetType) || boolean.class.equals(targetType)) {
            return false;
        }
        return "TEST_DATA";  // 默认返回字符串
    }

    private QueryResultDiff compareResults(String methodName, String mapperName, Object mysqlResult, Object dmResult, MethodConfig config) {
        QueryResultDiff diff = new QueryResultDiff(methodName, mapperName);

        if (mysqlResult == null && dmResult == null) {
            return diff;
        }

        if (mysqlResult instanceof List && dmResult instanceof List) {
            compareListResults(diff, (List<?>) mysqlResult, (List<?>) dmResult, config);
            return diff;
        }

        if (mysqlResult instanceof Map && dmResult instanceof Map) {
            compareMapResults(diff, (Map<String, Object>) mysqlResult, (Map<String, Object>) dmResult);
            return diff;
        }

        if (!Objects.equals(mysqlResult, dmResult)) {
            diff.getDifferentValues().put("__value__", new FieldValueDiff(mysqlResult, dmResult));
        }

        return diff;
    }

    private void compareListResults(QueryResultDiff diff, List<?> mysqlList, List<?> dmList, MethodConfig config) {
        if (mysqlList.isEmpty() && dmList.isEmpty()) {
            return;
        }
        if (mysqlList.isEmpty() || dmList.isEmpty()) {
            diff.getDifferentValues().put("__size__", new FieldValueDiff(mysqlList.size(), dmList.size()));
            return;
        }

        if (mysqlList.get(0) instanceof Map && dmList.get(0) instanceof Map) {
            Map<String, Object> mysqlMap = (Map<String, Object>) mysqlList.get(0);
            Map<String, Object> dmMap = (Map<String, Object>) dmList.get(0);

            String matchField = config != null ? config.matchField : null;
            if (matchField != null && mysqlMap.containsKey(matchField)) {
                Object matchValue = mysqlMap.get(matchField);
                Map<String, Object> dmMatch = findByField(dmList, matchField, matchValue);
                if (dmMatch != null) {
                    dmMap = dmMatch;
                }
            }

            compareMapResults(diff, mysqlMap, dmMap);
        } else if (!mysqlList.equals(dmList)) {
            diff.getDifferentValues().put("__list__", new FieldValueDiff(mysqlList, dmList));
        }
    }

    private Map<String, Object> findByField(List<?> list, String field, Object value) {
        for (Object item : list) {
            if (item instanceof Map) {
                Map<String, Object> map = (Map<String, Object>) item;
                if (Objects.equals(map.get(field), value)) {
                    return map;
                }
            }
        }
        return null;
    }

    private void compareMapResults(QueryResultDiff diff, Map<String, Object> mysqlMap, Map<String, Object> dmMap) {
        SqlUtils.MapComparisonResult mapComparisonResult = SqlUtils.compareMapKeys(mysqlMap, dmMap);
        diff.getMysqlOnlyFields().addAll(mapComparisonResult.getOnlyInFirst());
        diff.getDmOnlyFields().addAll(mapComparisonResult.getOnlyInSecond());

        for (String key : mapComparisonResult.getCommon()) {
            Object mysqlValue = mysqlMap.get(key);
            Object dmValue = dmMap.get(key);
            if (!Objects.equals(mysqlValue, dmValue)) {
                diff.getDifferentValues().put(key, new FieldValueDiff(mysqlValue, dmValue));
            }
        }
    }

    private String normalizeKey(String key) {
        return key.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
    }

    private String formatFieldSet(Set<String> fields) {
        List<String> list = new ArrayList<>();
        for (String field : fields) {
            list.add(toCamelCase(field));
        }
        return list.toString();
    }

    private String toCamelCase(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String normalized = value.replace('.', '_');
        if (normalized.contains("_")) {
            String[] parts = normalized.toLowerCase(Locale.ROOT).split("_+");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                if (part.isEmpty()) {
                    continue;
                }
                if (i == 0) {
                    sb.append(part);
                } else {
                    sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
                }
            }
            return sb.toString();
        }
        if (value.equals(value.toUpperCase(Locale.ROOT))) {
            return value.toLowerCase(Locale.ROOT);
        }
        return value;
    }

    private Map<String, MethodConfig> loadConfigs(String paramsFile) {
        String fileName = paramsFile.startsWith(PARAMS_DIR + "/") ? paramsFile : PARAMS_DIR + "/" + paramsFile;
        try {
            ClassPathResource resource = new ClassPathResource(fileName);
            if (!resource.exists()) {
                return Collections.emptyMap();
            }
            try (InputStream in = resource.getInputStream()) {
                return objectMapper.readValue(in, new TypeReference<Map<String, MethodConfig>>() {});
            }
        } catch (Exception e) {
            System.err.println("Failed to load config: " + fileName + ", error: " + e.getMessage());
            return Collections.emptyMap();
        }
    }

    private List<MapperPair> loadMapperPairs() {
        try {
            ClassPathResource resource = new ClassPathResource(MAPPER_LIST_PATH);
            if (!resource.exists()) {
                return Collections.emptyList();
            }
            try (InputStream in = resource.getInputStream()) {
                return objectMapper.readValue(in, new TypeReference<List<MapperPair>>() {});
            }
        } catch (Exception e) {
            System.err.println("Failed to load mapper list: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private Class<?> resolveMapperClass(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private XmlInfo loadXmlInfo(String mapperSimpleName) {
        Path mapperRoot = Paths.get("src", "main", "resources", "mapper");
        if (!Files.exists(mapperRoot)) {
            return null;
        }
        try {
            Optional<Path> match = Files.walk(mapperRoot)
                    .filter(path -> path.getFileName().toString().endsWith(".xml"))
                    .filter(path -> xmlHasNamespace(path, mapperSimpleName))
                    .findFirst();
            if (!match.isPresent()) {
                return null;
            }
            return parseXmlInfo(match.get());
        } catch (IOException e) {
            return null;
        }
    }
    
    private Path findXmlPath(String mapperSimpleName, String subFolder) {
        Path mapperRoot = Paths.get("src", "main", "resources", "mapper", subFolder);
        if (!Files.exists(mapperRoot)) {
            return null;
        }
        try {
            Optional<Path> match = Files.walk(mapperRoot)
                    .filter(path -> path.getFileName().toString().endsWith(".xml"))
                    .filter(path -> xmlHasNamespace(path, mapperSimpleName))
                    .findFirst();
            return match.orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private boolean xmlHasNamespace(Path path, String mapperSimpleName) {
        try {
            String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            return text.contains("namespace=\"ly.dms.dm.mapper.mysql." + mapperSimpleName + "\"") ||
                   text.contains("namespace=\"ly.dms.dm.mapper.mysql." + mapperSimpleName + "\"") ||
                   text.contains("namespace=\"ly.dms.dm.mapper." + mapperSimpleName + "\"");
        } catch (IOException e) {
            return false;
        }
    }

    private XmlInfo parseXmlInfo(Path path) throws IOException {
        String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        Set<String> keys = new LinkedHashSet<>();
        Matcher keyMatcher = Pattern.compile("#\\{([^}]+)\\}").matcher(text);
        while (keyMatcher.find()) {
            String key = normalizeMyBatisKey(keyMatcher.group(1).split(",")[0].trim());
            if (!key.isEmpty()) {
                keys.add(key);
            }
        }
        Set<String> collections = new LinkedHashSet<>();
        Matcher foreachMatcher = Pattern.compile("(?s)<foreach\\s+[^>]*collection=\"([^\"]+)\"[^>]*>").matcher(text);
        while (foreachMatcher.find()) {
            String collection = normalizeMyBatisKey(foreachMatcher.group(1));
            if (!collection.isEmpty()) {
                collections.add(collection);
            }
        }
        return new XmlInfo(keys, collections);
    }

    private String normalizeMyBatisKey(String rawKey) {
        if (rawKey == null) {
            return "";
        }
        String key = rawKey.trim();
        if (key.isEmpty()) {
            return "";
        }

        int commaIndex = key.indexOf(',');
        if (commaIndex >= 0) {
            key = key.substring(0, commaIndex).trim();
        }
        int methodIndex = key.indexOf(".split(");
        if (methodIndex >= 0) {
            key = key.substring(0, methodIndex);
        }
        methodIndex = key.indexOf(".size(");
        if (methodIndex >= 0) {
            key = key.substring(0, methodIndex);
        }
        methodIndex = key.indexOf(".length");
        if (methodIndex >= 0) {
            key = key.substring(0, methodIndex);
        }

        if (key.startsWith("param.")) {
            key = key.substring("param.".length());
        } else if (key.startsWith("info.")) {
            key = key.substring("info.".length());
        } else if (key.startsWith("map.")) {
            key = key.substring("map.".length());
        }

        return key.trim();
    }
    
    private String extractSqlFromXml(Path xmlPath, String methodName) {
        try {
            String content = new String(Files.readAllBytes(xmlPath), StandardCharsets.UTF_8);
            // 匹配 <select id="methodName" ...> ... </select> 或 <insert/update/delete>
            Pattern pattern = Pattern.compile(
                "(?s)<(?:select|insert|update|delete)\\s+[^>]*id=\"" + methodName + "\"[^>]*>(.*?)</(?:select|insert|update|delete)>",
                Pattern.CASE_INSENSITIVE
            );
            Matcher matcher = pattern.matcher(content);
            if (matcher.find()) {
                String sql = matcher.group(1).trim();
                // 清理注释和多余空白
                sql = sql.replaceAll("<!--.*?-->", "")
                         .replaceAll("\\s+", " ")
                         .trim();
                return sql;
            }
        } catch (IOException e) {
            return "Failed to extract SQL: " + e.getMessage();
        }
        return "SQL not found in XML";
    }

    private void writeReport(List<QueryResultDiff> diffs, List<MethodError> errors, 
                             List<SqlExecutionRecord> sqlRecords, int totalCompared, String mapperName) {
        // 从 Mapper 类名生成文件名和文件夹名
        // IClaimStatementMapper -> ClaimStatement/claimStatementCompare.txt
        String mapperFolderName = extractMapperFolderName(mapperName);
        String fileName = generateReportFileName(mapperName);
        Path mapperDir = Paths.get("src", "test", "resources", "compare", mapperFolderName);
        
        try {
            Files.createDirectories(mapperDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create mapper directory: " + mapperDir, e);
        }
        
        Path path = mapperDir.resolve(fileName);
        
        StringBuilder sb = new StringBuilder();
        sb.append("=".repeat(80)).append("\n");
        sb.append(extractMapperDisplayName(mapperName)).append(" Mapper Compare Report\n");
        sb.append("=".repeat(80)).append("\n");
        
        // 计算实际的错误数量（包括 MySQL 和 DM 的错误）
        long actualErrorCount = sqlRecords.stream().filter(r -> r.hasError).count();
        
        sb.append("Total compared: ").append(totalCompared).append("\n");
        sb.append("Success (no diff): ").append(totalCompared - diffs.size() - actualErrorCount).append("\n");
        sb.append("Diff count: ").append(diffs.size()).append("\n");
        sb.append("Error count: ").append(actualErrorCount).append("\n");
        sb.append("=".repeat(80)).append("\n\n");

        // 输出所有 SQL 执行记录（ERROR 优先）
        sb.append("=== SQL Execution Records (Parameters Merged) ===\n");
        sb.append("Note: Records are sorted by priority: [ERROR] > [DIFF] > [SUCCESS]\n\n");
        
        // 排序：ERROR > DIFF > SUCCESS
        List<SqlExecutionRecord> sortedRecords = new ArrayList<>(sqlRecords);
        sortedRecords.sort((r1, r2) -> {
            if (r1.hasError != r2.hasError) {
                return r1.hasError ? -1 : 1;  // ERROR 排前面
            }
            if (r1.hasDiff != r2.hasDiff) {
                return r1.hasDiff ? -1 : 1;   // DIFF 排前面
            }
            return 0;  // SUCCESS 保持原顺序
        });
        
        for (SqlExecutionRecord record : sortedRecords) {
            sb.append("-".repeat(80)).append("\n");
            sb.append("Method: ").append(record.methodName);
            sb.append(" [").append(record.methodType).append("]");
            if (record.hasError) {
                sb.append(" [ERROR]");
            } else if (record.hasDiff) {
                sb.append(" [DIFF]");
            } else {
                sb.append(" [SUCCESS]");
            }
            sb.append("\n");
            sb.append("Parameters: ").append(record.params).append("\n");
            
            // 如果是增删改操作，显示影响行数
            if ("MODIFY".equals(record.methodType) && !record.hasError) {
                sb.append("\n");
                sb.append("MySQL Affected Rows: ").append(record.mysqlResult != null ? record.mysqlResult : "N/A").append("\n");
                sb.append("DM Affected Rows: ").append(record.dmResult != null ? record.dmResult : "N/A").append("\n");
                if (record.hasDiff) {
                    sb.append("⚠️ Affected rows differ!\n");
                }
            }
            
            // 如果有错误，显示错误信息
            if (record.hasError && record.errorMessage != null) {
                sb.append("\n❌ Error Message: ").append(record.errorMessage).append("\n");
                if (record.errorCause != null) {
                    sb.append("   Root Cause: ").append(record.errorCause).append("\n");
                }
            }
            sb.append("\n");
            
            sb.append("MySQL SQL (Executable):\n");
            sb.append(formatSqlForDisplay(record.mysqlSql)).append("\n");
            if (record.mysqlError != null) {
                sb.append("  ❌ MySQL Error: ").append(record.mysqlError).append("\n");
            }
            sb.append("\n");
            
            sb.append("DM SQL (Executable):\n");
            sb.append(formatSqlForDisplay(record.dmSql)).append("\n");
            if (record.dmError != null) {
                sb.append("  ❌ DM Error: ").append(record.dmError).append("\n");
            }
            sb.append("-".repeat(80)).append("\n\n");
        }

        if (!errors.isEmpty()) {
            sb.append("=== Errors Details ===\n");
            for (MethodError error : errors) {
                sb.append("-".repeat(80)).append("\n");
                sb.append("Method: ").append(error.methodName).append("\n");
                sb.append("Message: ").append(error.message).append("\n");
                if (error.causeMessage != null) {
                    sb.append("Cause: ").append(error.causeMessage).append("\n");
                }
                sb.append("\n");
            }
        }

        if (!diffs.isEmpty()) {
            sb.append("=== Diffs Details ===\n");
            for (QueryResultDiff diff : diffs) {
                sb.append("-".repeat(80)).append("\n");
                sb.append("Method: ").append(diff.getMethodName()).append("\n");
                if (!diff.getMysqlOnlyFields().isEmpty()) {
                    sb.append("  MySQL-only fields: ").append(formatFieldSet(diff.getMysqlOnlyFields())).append("\n");
                }
                if (!diff.getDmOnlyFields().isEmpty()) {
                    sb.append("  DM-only fields: ").append(formatFieldSet(diff.getDmOnlyFields())).append("\n");
                }
                if (!diff.getDifferentValues().isEmpty()) {
                    sb.append("  Different values:\n");
                    for (Map.Entry<String, FieldValueDiff> entry : diff.getDifferentValues().entrySet()) {
                        sb.append("    ").append(toCamelCase(entry.getKey()))
                                .append(": MySQL=").append(entry.getValue().getMysqlValue())
                                .append(" | DM=").append(entry.getValue().getDmValue())
                                .append("\n");
                    }
                }
                sb.append("\n");
            }
        }

        try {
            Files.createDirectories(path.getParent());
            Files.write(path, sb.toString().getBytes(StandardCharsets.UTF_8));
            System.out.println("Compare report written to: " + path.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to write report: " + e.getMessage());
        }
    }
    
    /**
     * 从 Mapper 类名生成报告文件名
     * IClaimStatementMapper -> claimStatementCompare.txt
     * IClaimStatementMapperMysql -> claimStatementCompare.txt
     */
    private String generateReportFileName(String mapperClassName) {
        String name = normalizeMapperName(mapperClassName);
        if (!name.isEmpty()) {
            name = Character.toLowerCase(name.charAt(0)) + name.substring(1);
        }
        return name + "Compare.txt";
    }
    
    /**
     * 提取用于显示的 Mapper 名称
     * IClaimStatementMapper -> ClaimStatement
     * IClaimStatementMapperMysql -> ClaimStatement
     */
    private String extractMapperDisplayName(String mapperClassName) {
        return normalizeMapperName(mapperClassName);
    }
    
    /**
     * 提取用于文件夹名称的 Mapper 名称
     */
    private String extractMapperFolderName(String mapperClassName) {
        return extractMapperDisplayName(mapperClassName);
    }

    /**
     * 规范化 Mapper 类名：移除 I 前缀、Mysql 后缀、Mapper 后缀
     */
    private String normalizeMapperName(String mapperClassName) {
        String name = mapperClassName;
        if (name.startsWith("I") && name.length() > 1 && Character.isUpperCase(name.charAt(1))) {
            name = name.substring(1);
        }
        if (name.endsWith("Mysql")) {
            name = name.substring(0, name.length() - 5);
        }
        if (name.endsWith("Mapper")) {
            name = name.substring(0, name.length() - 6);
        }
        return name;
    }
    
    private String formatSqlForDisplay(String sql) {
        if (sql == null || sql.isEmpty()) {
            return "  (empty)";
        }
        // 简单格式化：为长 SQL 添加缩进
        if (sql.length() > 100) {
            return "  " + sql.replace(" WHERE ", "\n  WHERE ")
                              .replace(" FROM ", "\n  FROM ")
                              .replace(" LEFT JOIN ", "\n  LEFT JOIN ")
                              .replace(" INNER JOIN ", "\n  INNER JOIN ")
                              .replace(" ORDER BY ", "\n  ORDER BY ")
                              .replace(" GROUP BY ", "\n  GROUP BY ")
                              .replace(" AND ", "\n    AND ")
                              .replace(" OR ", "\n    OR ");
        }
        return "  " + sql;
    }

    private static class MethodError {
        final String methodName;
        final String message;
        final String causeMessage;
        final String mysqlSql;
        final String dmSql;
        final String params;

        MethodError(String methodName, Exception e, String mysqlSql, String dmSql, String params) {
            this.methodName = methodName;
            this.message = e.getMessage();
            Throwable cause = e.getCause();
            this.causeMessage = cause != null ? cause.getMessage() : null;
            this.mysqlSql = mysqlSql;
            this.dmSql = dmSql;
            this.params = params;
        }
    }
    
    private static class SqlExecutionRecord {
        final String methodName;
        final String mysqlSql;
        final String dmSql;
        final String params;
        final boolean hasError;
        final boolean hasDiff;
        final String errorMessage;
        final String errorCause;
        final String methodType;  // QUERY 或 MODIFY
        final Object mysqlResult;  // 增删改的结果
        final Object dmResult;     // 增删改的结果
        final String mysqlError;   // MySQL 执行错误
        final String dmError;      // DM 执行错误
        
        SqlExecutionRecord(String methodName, String mysqlSql, String dmSql, String params, 
                          boolean hasError, boolean hasDiff) {
            this(methodName, mysqlSql, dmSql, params, hasError, hasDiff, null, null, "QUERY", null, null, null, null);
        }
        
        SqlExecutionRecord(String methodName, String mysqlSql, String dmSql, String params, 
                          boolean hasError, boolean hasDiff, String errorMessage, String errorCause) {
            this(methodName, mysqlSql, dmSql, params, hasError, hasDiff, errorMessage, errorCause, "QUERY", null, null, null, null);
        }
        
        SqlExecutionRecord(String methodName, String mysqlSql, String dmSql, String params, 
                          boolean hasError, boolean hasDiff, String errorMessage, String errorCause, String methodType) {
            this(methodName, mysqlSql, dmSql, params, hasError, hasDiff, errorMessage, errorCause, methodType, null, null, null, null);
        }
        
        SqlExecutionRecord(String methodName, String mysqlSql, String dmSql, String params, 
                          boolean hasError, boolean hasDiff, String errorMessage, String errorCause, 
                          String methodType, Object mysqlResult, Object dmResult) {
            this(methodName, mysqlSql, dmSql, params, hasError, hasDiff, errorMessage, errorCause, methodType, mysqlResult, dmResult, null, null);
        }
        
        SqlExecutionRecord(String methodName, String mysqlSql, String dmSql, String params, 
                          boolean hasError, boolean hasDiff, String errorMessage, String errorCause, 
                          String methodType, Object mysqlResult, Object dmResult, String mysqlError, String dmError) {
            this.methodName = methodName;
            this.mysqlSql = mysqlSql;
            this.dmSql = dmSql;
            this.params = params;
            this.hasError = hasError;
            this.hasDiff = hasDiff;
            this.errorMessage = errorMessage;
            this.errorCause = errorCause;
            this.methodType = methodType != null ? methodType : "QUERY";
            this.mysqlResult = mysqlResult;
            this.dmResult = dmResult;
            this.mysqlError = mysqlError;
            this.dmError = dmError;
        }
    }

    private static class MethodConfig {
        public String matchField;
        public List<Object> params;
    }

    private static class MapperPair {
        public String mysqlMapper;
        public String dmMapper;
        public String paramsFile;
    }

    private static class XmlInfo {
        final Set<String> keys;
        final Set<String> collections;

        XmlInfo(Set<String> keys, Set<String> collections) {
            this.keys = keys;
            this.collections = collections;
        }
    }

    private Method findMatchingMethod(Class<?> dmMapperClass, Method mysqlMethod) {
        try {
            return dmMapperClass.getMethod(mysqlMethod.getName(), mysqlMethod.getParameterTypes());
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
    
    private String formatParams(Object[] params) {
        if (params == null || params.length == 0) {
            return "No parameters";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < params.length; i++) {
            if (i > 0) sb.append(", ");
            Object param = params[i];
            if (param == null) {
                sb.append("null");
            } else if (param instanceof String) {
                sb.append("\"").append(param).append("\"");
            } else if (param instanceof Map) {
                sb.append(param.toString());
            } else if (param instanceof List) {
                sb.append(param.toString());
            } else {
                sb.append(param);
            }
        }
        return sb.toString();
    }
    
    private String mergeSqlWithParams(String sql, Object[] params) {
        if (sql == null || sql.isEmpty()) {
            return sql;
        }
        if (params == null || params.length == 0) {
            return sql;
        }
        
        String result = sql;
        int paramIndex = 0;
        
        // 处理 #{paramName} 格式的占位符（Map 参数）
        if (params.length == 1 && params[0] instanceof Map) {
            Map<?, ?> paramMap = (Map<?, ?>) params[0];
            Pattern pattern = Pattern.compile("#\\{([^}]+)\\}");
            Matcher matcher = pattern.matcher(result);
            StringBuffer sb = new StringBuffer();
            
            while (matcher.find()) {
                String key = matcher.group(1).split(",")[0].trim();
                Object value = paramMap.get(key);
                String replacement = formatSqlValue(value);
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(sb);
            result = sb.toString();
        }
        
        // 处理 ? 占位符（按顺序替换参数）
        Pattern pattern = Pattern.compile("\\?");
        Matcher matcher = pattern.matcher(result);
        StringBuffer sb = new StringBuffer();
        
        while (matcher.find() && paramIndex < params.length) {
            Object param = params[paramIndex++];
            
            // 如果参数是 Map，尝试提取单个值
            if (param instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) param;
                if (map.size() == 1) {
                    param = map.values().iterator().next();
                }
            }
            
            String replacement = formatSqlValue(param);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        
        return sb.toString();
    }
    
    private String formatSqlValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof String) {
            String str = (String) value;
            // 转义单引号
            str = str.replace("'", "''");
            return "'" + str + "'";
        }
        if (value instanceof java.util.Date) {
            return "'" + value.toString() + "'";
        }
        if (value instanceof java.time.LocalDate || value instanceof java.time.LocalDateTime) {
            return "'" + value.toString() + "'";
        }
        if (value instanceof List) {
            List<?> list = (List<?>) value;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(formatSqlValue(list.get(i)));
            }
            return sb.toString();
        }
        // 数字、布尔值等直接返回
        return value.toString();
    }

    private java.util.Date parseDateString(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        if (v.isEmpty()) {
            return null;
        }
        String[] patterns = new String[] {
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd"
        };
        for (String p : patterns) {
            try {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(p);
                sdf.setLenient(false);
                return sdf.parse(v);
            } catch (java.text.ParseException ignored) {
            }
        }
        return null;
    }

    private LocalDateTime parseLocalDateTimeString(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        if (v.isEmpty()) {
            return null;
        }
        try {
            if (v.length() == 10) {
                return LocalDate.parse(v).atStartOfDay();
            }
            return LocalDateTime.parse(v.replace(' ', 'T'));
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDate parseLocalDateString(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        if (v.isEmpty()) {
            return null;
        }
        try {
            if (v.length() >= 10) {
                return LocalDate.parse(v.substring(0, 10));
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }
}
