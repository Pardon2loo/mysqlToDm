package ly.dms.dm.entity.user;

import java.io.Serializable;

public class CenterSSOAuthUserDTO implements Serializable {
    private static final long serialVersionUID = -4417534533342137743L;
    /**
     * 用户ID
     */
    String sub;
    /**
     * 用户主数据ID
     */
    String name;
    /**
     * 用户手机号
     */
    String phoneNumber;
    /**
     * 用户邮箱
     */
    String email;
    /**
     * 用户姓名
     */
    String userName;

    public String getSub() {
        return sub;
    }

    public void setSub(String sub) {
        this.sub = sub;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }
}
