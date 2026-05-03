package ly.dms.dm.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 用户表
 * </p>
 *
 * @author ly-busicen
 * @since 2020-04-11
 */
@TableName("t_eap_sys_user")
public class UscSysUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    @TableId("USER_ID")
    private String userId;

    /**
     * 员工ID
     */
    @TableField("EMP_ID")
    private String empId;

    /**
     * 登录名称
     */
    @TableField("USER_NAME")
    private String userName;

    /**
     * 密码
     */
    @TableField("PASSWORD")
    private String password;

    /**
     * 用户类型
     */
    @TableField("USER_TYPE")
    private Integer userType;

    /**
     * 说明
     */
    @TableField("USER_DESC")
    private String userDesc;

    /**
     * 用户所属组织
     */
    @TableField("ORG_ID")
    private String orgId;

    /**
     * 生效日期
     */
    @TableField("ACTIVE_DATE")
    private LocalDateTime activeDate;

    /**
     * 失效日期
     */
    @TableField("DISABLE_DATE")
    private LocalDateTime disableDate;

    /**
     * 是否有效
     */
    @TableField("ENABLED")
    private Integer enabled;

    /**
     * 是否内置
     */
    @TableField("BUILT_IN")
    private Integer builtIn;

    /**
     * 创建人
     */
    @TableField("CREATED_BY")
    private String createdBy;

    /**
     * 创建时间
     */
    @TableField("CREATED_TIME")
    private LocalDateTime createdTime;

    /**
     * 最后修改人
     */
    @TableField("LAST_UPDATED_BY")
    private String lastUpdatedBy;

    /**
     * 最后修改时间
     */
    @TableField("LAST_UPDATED_TIME")
    private LocalDateTime lastUpdatedTime;

    @TableField("USER_NICKNAME")
    private String userNickname;

    @TableField("LYCCUSER_ID")
    private String lyccuserId;

    @TableField("LYCC_NO")
    private String lyccNo;

    @TableField("EMP_NAME")
    private String empName;

    @TableField("EMP_CODE")
    private String empCode;

    @TableField("SEX")
    private Integer sex;

    @TableField("EMAIL")
    private String email;

    @TableField("MOBILE")
    private String mobile;

    @TableField("OFFICEPHONE")
    private String officephone;

    @TableField("HOMEPHONE")
    private String homephone;

    @TableField("WORKSIGNATURE")
    private String worksignature;

    @TableField("HEADPHOTO")
    private String headphoto;

    @TableField("ATTRIBUTE1")
    private String attribute1;

    @TableField("ATTRIBUTE2")
    private String attribute2;

    @TableField("ATTRIBUTE3")
    private String attribute3;

    @TableField("ATTRIBUTE4")
    private String attribute4;

    @TableField("ATTRIBUTE5")
    private String attribute5;

    private String currdate;

    private Integer errnums;

    private String updatepwdtime;

    @TableField("LOGINSTATUS")
    private Integer loginstatus;

    @TableField("USER_WXID")
    private String userWxid;

    private LocalDateTime lastLoginTime;

    private Integer block;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
    public String getEmpId() {
        return empId;
    }

    public void setEmpId(String empId) {
        this.empId = empId;
    }
    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
    public Integer getUserType() {
        return userType;
    }

    public void setUserType(Integer userType) {
        this.userType = userType;
    }
    public String getUserDesc() {
        return userDesc;
    }

    public void setUserDesc(String userDesc) {
        this.userDesc = userDesc;
    }
    public String getOrgId() {
        return orgId;
    }

    public void setOrgId(String orgId) {
        this.orgId = orgId;
    }
    public LocalDateTime getActiveDate() {
        return activeDate;
    }

    public void setActiveDate(LocalDateTime activeDate) {
        this.activeDate = activeDate;
    }
    public LocalDateTime getDisableDate() {
        return disableDate;
    }

    public void setDisableDate(LocalDateTime disableDate) {
        this.disableDate = disableDate;
    }
    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }
    public Integer getBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(Integer builtIn) {
        this.builtIn = builtIn;
    }
    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
    public LocalDateTime getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(LocalDateTime createdTime) {
        this.createdTime = createdTime;
    }
    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy;
    }
    public LocalDateTime getLastUpdatedTime() {
        return lastUpdatedTime;
    }

    public void setLastUpdatedTime(LocalDateTime lastUpdatedTime) {
        this.lastUpdatedTime = lastUpdatedTime;
    }
    public String getUserNickname() {
        return userNickname;
    }

    public void setUserNickname(String userNickname) {
        this.userNickname = userNickname;
    }
    public String getLyccuserId() {
        return lyccuserId;
    }

    public void setLyccuserId(String lyccuserId) {
        this.lyccuserId = lyccuserId;
    }
    public String getLyccNo() {
        return lyccNo;
    }

    public void setLyccNo(String lyccNo) {
        this.lyccNo = lyccNo;
    }
    public String getEmpName() {
        return empName;
    }

    public void setEmpName(String empName) {
        this.empName = empName;
    }
    public String getEmpCode() {
        return empCode;
    }

    public void setEmpCode(String empCode) {
        this.empCode = empCode;
    }
    public Integer getSex() {
        return sex;
    }

    public void setSex(Integer sex) {
        this.sex = sex;
    }
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }
    public String getOfficephone() {
        return officephone;
    }

    public void setOfficephone(String officephone) {
        this.officephone = officephone;
    }
    public String getHomephone() {
        return homephone;
    }

    public void setHomephone(String homephone) {
        this.homephone = homephone;
    }
    public String getWorksignature() {
        return worksignature;
    }

    public void setWorksignature(String worksignature) {
        this.worksignature = worksignature;
    }
    public String getHeadphoto() {
        return headphoto;
    }

    public void setHeadphoto(String headphoto) {
        this.headphoto = headphoto;
    }
    public String getAttribute1() {
        return attribute1;
    }

    public void setAttribute1(String attribute1) {
        this.attribute1 = attribute1;
    }
    public String getAttribute2() {
        return attribute2;
    }

    public void setAttribute2(String attribute2) {
        this.attribute2 = attribute2;
    }
    public String getAttribute3() {
        return attribute3;
    }

    public void setAttribute3(String attribute3) {
        this.attribute3 = attribute3;
    }
    public String getAttribute4() {
        return attribute4;
    }

    public void setAttribute4(String attribute4) {
        this.attribute4 = attribute4;
    }
    public String getAttribute5() {
        return attribute5;
    }

    public void setAttribute5(String attribute5) {
        this.attribute5 = attribute5;
    }
    public String getCurrdate() {
        return currdate;
    }

    public void setCurrdate(String currdate) {
        this.currdate = currdate;
    }
    public Integer getErrnums() {
        return errnums;
    }

    public void setErrnums(Integer errnums) {
        this.errnums = errnums;
    }
    public String getUpdatepwdtime() {
        return updatepwdtime;
    }

    public void setUpdatepwdtime(String updatepwdtime) {
        this.updatepwdtime = updatepwdtime;
    }
    public Integer getLoginstatus() {
        return loginstatus;
    }

    public void setLoginstatus(Integer loginstatus) {
        this.loginstatus = loginstatus;
    }
    public String getUserWxid() {
        return userWxid;
    }

    public void setUserWxid(String userWxid) {
        this.userWxid = userWxid;
    }
    public LocalDateTime getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(LocalDateTime lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }
    public Integer getBlock() {
        return block;
    }

    public void setBlock(Integer block) {
        this.block = block;
    }

    @Override
    public String toString() {
        return "SysUser{" +
        "userId=" + userId +
        ", empId=" + empId +
        ", userName=" + userName +
        ", password=" + password +
        ", userType=" + userType +
        ", userDesc=" + userDesc +
        ", orgId=" + orgId +
        ", activeDate=" + activeDate +
        ", disableDate=" + disableDate +
        ", enabled=" + enabled +
        ", builtIn=" + builtIn +
        ", createdBy=" + createdBy +
        ", createdTime=" + createdTime +
        ", lastUpdatedBy=" + lastUpdatedBy +
        ", lastUpdatedTime=" + lastUpdatedTime +
        ", userNickname=" + userNickname +
        ", lyccuserId=" + lyccuserId +
        ", lyccNo=" + lyccNo +
        ", empName=" + empName +
        ", empCode=" + empCode +
        ", sex=" + sex +
        ", email=" + email +
        ", mobile=" + mobile +
        ", officephone=" + officephone +
        ", homephone=" + homephone +
        ", worksignature=" + worksignature +
        ", headphoto=" + headphoto +
        ", attribute1=" + attribute1 +
        ", attribute2=" + attribute2 +
        ", attribute3=" + attribute3 +
        ", attribute4=" + attribute4 +
        ", attribute5=" + attribute5 +
        ", currdate=" + currdate +
        ", errnums=" + errnums +
        ", updatepwdtime=" + updatepwdtime +
        ", loginstatus=" + loginstatus +
        ", userWxid=" + userWxid +
        ", lastLoginTime=" + lastLoginTime +
        ", block=" + block +
        "}";
    }
}
