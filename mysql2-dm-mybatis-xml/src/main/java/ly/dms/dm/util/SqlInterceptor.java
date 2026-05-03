package ly.dms.dm.util;

import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.ResultHandler;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.sql.Statement;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MyBatis SQL 拦截器，用于捕获实际执行的完整 SQL 语句
 */
@Intercepts({
    @Signature(type = StatementHandler.class, method = "query", args = {Statement.class, ResultHandler.class}),
    @Signature(type = StatementHandler.class, method = "update", args = {Statement.class}),
    @Signature(type = StatementHandler.class, method = "batch", args = {Statement.class})
})
@Component
public class SqlInterceptor implements Interceptor {
    
    // 使用 ThreadLocal 存储当前线程的 SQL 执行记录
    private static final ThreadLocal<String> CURRENT_SQL = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_DATA_SOURCE = new ThreadLocal<>();
    
    public static void setDataSource(String dataSource) {
        CURRENT_DATA_SOURCE.set(dataSource);
    }
    
    public static String getLastExecutedSql() {
        return CURRENT_SQL.get();
    }
    
    public static void clearLastExecutedSql() {
        CURRENT_SQL.remove();
        CURRENT_DATA_SOURCE.remove();
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        StatementHandler statementHandler = (StatementHandler) invocation.getTarget();
        BoundSql boundSql = statementHandler.getBoundSql();
        
        // 获取原始 SQL
        String sql = boundSql.getSql();
        
        // 获取参数对象
        Object parameterObject = boundSql.getParameterObject();
        
        // 获取参数映射
        List<ParameterMapping> parameterMappings = boundSql.getParameterMappings();
        
        // 生成完整的可执行 SQL
        String completeSql = generateCompleteSql(sql, parameterObject, parameterMappings, boundSql);
        
        // 存储到 ThreadLocal
        CURRENT_SQL.set(completeSql);
        
        // 执行原始方法
        return invocation.proceed();
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // 可以从配置文件读取属性
    }
    
    /**
     * 生成完整的可执行 SQL
     */
    private String generateCompleteSql(String sql, Object parameterObject, 
                                      List<ParameterMapping> parameterMappings, 
                                      BoundSql boundSql) {
        // 移除多余的空格和换行
        sql = sql.replaceAll("\\s+", " ").trim();
        
        if (parameterMappings == null || parameterMappings.isEmpty()) {
            return sql;
        }
        
        // 替换参数
        for (ParameterMapping parameterMapping : parameterMappings) {
            String propertyName = parameterMapping.getProperty();
            Object value = null;
            
            if (boundSql.hasAdditionalParameter(propertyName)) {
                value = boundSql.getAdditionalParameter(propertyName);
            } else if (parameterObject != null) {
                value = getParameterValue(parameterObject, propertyName);
            }
            
            String valueStr = formatSqlValue(value);
            sql = sql.replaceFirst("\\?", Matcher.quoteReplacement(valueStr));
        }
        
        return sql;
    }
    
    /**
     * 从参数对象中获取属性值
     */
    private Object getParameterValue(Object parameterObject, String propertyName) {
        if (parameterObject == null) {
            return null;
        }
        
        // 处理嵌套属性（如 dto.vin）
        if (propertyName.contains(".")) {
            String[] parts = propertyName.split("\\.", 2);
            String prefix = parts[0];       // 例如 "dto"
            String property = parts[1];     // 例如 "vin"
            
            // 先获取前缀对应的对象
            Object nestedObject = getParameterValue(parameterObject, prefix);
            if (nestedObject == null) {
                return null;
            }
            
            // 再从嵌套对象中获取属性
            return getParameterValue(nestedObject, property);
        }
        
        // 如果是 Map，直接获取
        if (parameterObject instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) parameterObject;
            return map.get(propertyName);
        }
        
        // 如果是简单类型，直接返回
        if (isSimpleType(parameterObject.getClass())) {
            return parameterObject;
        }
        
        // 通过反射获取属性值
        try {
            Field field = findField(parameterObject.getClass(), propertyName);
            if (field != null) {
                field.setAccessible(true);
                return field.get(parameterObject);
            }
        } catch (Exception e) {
            // 忽略异常
        }
        
        return null;
    }
    
    /**
     * 查找字段（包括父类）
     */
    private Field findField(Class<?> clazz, String fieldName) {
        while (clazz != null && clazz != Object.class) {
            try {
                return clazz.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        return null;
    }
    
    /**
     * 判断是否为简单类型
     */
    private boolean isSimpleType(Class<?> clazz) {
        return clazz.isPrimitive() 
            || clazz == String.class 
            || Number.class.isAssignableFrom(clazz)
            || clazz == Boolean.class
            || clazz == Character.class
            || clazz == Date.class
            || clazz.isEnum();
    }
    
    /**
     * 格式化 SQL 参数值
     */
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
        
        if (value instanceof Date) {
            return "'" + value.toString() + "'";
        }
        
        if (value instanceof java.time.LocalDate || value instanceof java.time.LocalDateTime) {
            return "'" + value.toString() + "'";
        }
        
        if (value instanceof Collection) {
            Collection<?> collection = (Collection<?>) value;
            StringBuilder sb = new StringBuilder();
            int i = 0;
            for (Object item : collection) {
                if (i++ > 0) sb.append(", ");
                sb.append(formatSqlValue(item));
            }
            return sb.toString();
        }
        
        // 数字、布尔值等直接返回
        return value.toString();
    }
}
