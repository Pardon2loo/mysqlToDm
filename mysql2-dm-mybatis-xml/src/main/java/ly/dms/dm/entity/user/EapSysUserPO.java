package ly.dms.dm.entity.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户表
 *
 * @author pengpeng
 * @date 2023/03/03
 */
@TableName("t_eap_sys_user")
public class EapSysUserPO implements Serializable {
    private static final long serialVersionUID = 4532887323503264990L;


    /**
     * 用户id
     */
    private String userId;

    /**
     * 员工id
     */
    private String empId;

    /**
     * 中台用户id
     */
    private String centerUserId;

    /**
     * 登录名称
     */
    private String userName;

    /**
     * 密码
     */
    private String password;

    /**
     * 用户类型
     */
    private Integer userType;

    /**
     * 说明
     */
    private String userDesc;

    /**
     * 用户所属组织
     */
    private String orgId;

    /**
     * 生效日期
     */
    private Date activeDate;

    /**
     * 失效日期
     */
    private Date disableDate;

    /**
     * 是否有效
     */
    private Integer enabled;

    /**
     * 是否内置
     */
    private Integer builtIn;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 创建时间
     */
    private Date createdTime;

    /**
     * 最后修改人
     */
    private String lastUpdatedBy;

    /**
     * 最后修改时间
     */
    private Date lastUpdatedTime;

    /**
     * user_nickname
     */
    private String userNickname;

    /**
     * lyccuser_id
     */
    private String lyccuserId;

    /**
     * lycc_no
     */
    private String lyccNo;

    /**
     * emp_name
     */
    private String empName;

    /**
     * emp_code
     */
    private String empCode;

    /**
     * sex
     */
    private Integer sex;

    /**
     * email
     */
    private String email;

    /**
     * mobile
     */
    private String mobile;

    /**
     * officephone
     */
    private String officephone;

    /**
     * homephone
     */
    private String homephone;

    /**
     * worksignature
     */
    private String worksignature;

    /**
     * headphoto
     */
    private String headphoto;

    /**
     * attribute1
     */
    private String attribute1;

    /**
     * attribute2
     */
    private String attribute2;

    /**
     * attribute3
     */
    private String attribute3;

    /**
     * attribute4
     */
    private String attribute4;

    /**
     * attribute5
     */
    private String attribute5;

    /**
     * currdate
     */
    private String currdate;

    /**
     * errnums
     */
    private Integer errnums;

    /**
     * updatepwdtime
     */
    private String updatepwdtime;

    /**
     * loginstatus
     */
    private Integer loginstatus;

    /**
     * user_wxid
     */
    private String userWxid;

    /**
     * last_login_time
     */
    private Date lastLoginTime;

    /**
     * block
     */
    private Integer block;

    /**
     * 用户创建类型：1：腾讯中台接收 2：dms自建
     */
    private String createType;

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

    public String getCenterUserId() {
        return centerUserId;
    }

    public void setCenterUserId(String centerUserId) {
        this.centerUserId = centerUserId;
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

    public Date getActiveDate() {
        return activeDate;
    }

    public void setActiveDate(Date activeDate) {
        this.activeDate = activeDate;
    }

    public Date getDisableDate() {
        return disableDate;
    }

    public void setDisableDate(Date disableDate) {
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

    public Date getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(Date createdTime) {
        this.createdTime = createdTime;
    }

    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy;
    }

    public Date getLastUpdatedTime() {
        return lastUpdatedTime;
    }

    public void setLastUpdatedTime(Date lastUpdatedTime) {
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

    public Date getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(Date lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }

    public Integer getBlock() {
        return block;
    }

    public void setBlock(Integer block) {
        this.block = block;
    }

    public String getCreateType() {
        return createType;
    }

    public void setCreateType(String createType) {
        this.createType = createType;
    }
}
