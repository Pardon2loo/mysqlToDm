package ly.dms.dm.entity.dto;

/**
 * 字段值差异信息
 */
public class FieldValueDiff {
    private Object mysqlValue;
    private Object dmValue;
    
    public FieldValueDiff(Object mysqlValue, Object dmValue) {
        this.mysqlValue = mysqlValue;
        this.dmValue = dmValue;
    }
    
    public Object getMysqlValue() { return mysqlValue; }
    public Object getDmValue() { return dmValue; }
}
