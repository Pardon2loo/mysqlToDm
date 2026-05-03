package ly.dms.dm.entity;



import java.io.Serializable;

/**
 * 接收zt数据实体
 * @author wuyh
 * @since 2021/10/20 13:54
 */
public class ZTEmp implements Serializable {

    /**
     * 员工编码
     */
    //@CopyField(targetName = "empCode")
    private String code;
    /**
     *  员工姓名
     */
    //@CopyField(targetName = "empName")
    private String name;
    /**
     * 员工电话
     */
    //@CopyField(targetName = "mobile")
    private String mobileNumber;
    /**
     * 员工邮箱
     */
    //@CopyField(targetName = "email")
    private String email;
    /**
     * 入职日期
     */
    //@CopyField(targetName = "employDate")
    private String entryTime;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEntryTime() {
        return entryTime;
    }

    public void setEntryTime(String entryTime) {
        this.entryTime = entryTime;
    }

    @Override
    public String toString() {
        return "ZTEmp{" +
                "code='" + code + '\'' +
                ", name='" + name + '\'' +
                ", mobileNumber='" + mobileNumber + '\'' +
                ", email='" + email + '\'' +
                ", entryTime='" + entryTime + '\'' +
                '}';
    }
}
