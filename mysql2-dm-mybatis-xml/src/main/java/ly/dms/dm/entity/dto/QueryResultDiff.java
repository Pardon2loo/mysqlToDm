package ly.dms.dm.entity.dto;

import java.util.*;

/**
 * 存储查询结果差异信息
 */
public class QueryResultDiff {
    private String methodName;  // 方法名
    private String mapperName;  // Mapper名称
    private Set<String> mysqlOnlyFields;  // MySQL独有字段
    private Set<String> dmOnlyFields;      // DM独有字段
    private Map<String, FieldValueDiff> differentValues;  // 值不同的字段
    
    public QueryResultDiff(String methodName, String mapperName) {
        this.methodName = methodName;
        this.mapperName = mapperName;
        this.mysqlOnlyFields = new LinkedHashSet<>();
        this.dmOnlyFields = new LinkedHashSet<>();
        this.differentValues = new LinkedHashMap<>();
    }
    
    // getter和setter方法
    public String getMethodName() { return methodName; }
    public String getMapperName() { return mapperName; }
    public Set<String> getMysqlOnlyFields() { return mysqlOnlyFields; }
    public Set<String> getDmOnlyFields() { return dmOnlyFields; }
    public Map<String, FieldValueDiff> getDifferentValues() { return differentValues; }
    
    public boolean hasDifferences() {
        return !mysqlOnlyFields.isEmpty() || !dmOnlyFields.isEmpty() || !differentValues.isEmpty();
    }
}

