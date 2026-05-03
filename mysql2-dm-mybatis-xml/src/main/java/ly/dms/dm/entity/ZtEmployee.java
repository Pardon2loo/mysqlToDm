package ly.dms.dm.entity;

import java.io.Serializable;

/**
 * 转换zt数据实体
 * @author wuyh
 * @since 2021/10/20 13:54
 */
public class ZtEmployee implements Serializable {
    /**
     *  员工编码
     */
    private String empCode;
    /**
     * 员工姓名
     */
    private String empName;
    /**
     * 电话
     */
    private String mobile;
    /**
     * 邮箱
     */
    private String email;

    public String getEmpCode() {
        return empCode;
    }

    public void setEmpCode(String empCode) {
        this.empCode = empCode;
    }

    public String getEmpName() {
        return empName;
    }

    public void setEmpName(String empName) {
        this.empName = empName;
    }

    @Override
    public String toString() {
        return "ZtEmployee{" +
                "empCode='" + empCode + '\'' +
                ", empName='" + empName + '\'' +
                ", mobile='" + mobile + '\'' +
                ", email='" + email + '\'' +
                ", employDate='" + employDate + '\'' +
                '}';
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEmployDate() {
        return employDate;
    }

    public void setEmployDate(String employDate) {
        this.employDate = employDate;
    }

    /**
     * 入职日期
     */
    private String employDate;
}
