package ly.dms.dm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 *
 * </p>
 *
 * @author ly-busicen
 * @since 2020-01-08
 */
@TableName("t_eap_sys_user_org")
public class SysUserOrg implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("USER_ORG_ID")
    private String userOrgId;

    @TableField("USER_ID")
    private String userId;

    @TableField("ORG_REALATION_ID")
    private String orgRealationId;

    @TableField("ENABLED")
    private Integer enabled;

    @TableField("CREATED_BY")
    private String createdBy;

    @TableField("CREATED_TIME")
    private Date createdTime;

    @TableField("LAST_UPDATED_BY")
    private String lastUpdatedBy;

    @TableField("LAST_UPDATED_TIME")
    private Date lastUpdatedTime;

    @TableField("ORG_TEMPLATE")
    private String orgTemplate;

    @TableField("TENANCY_ID")
    private String tenancyId;

    public String getUserOrgId() {
        return userOrgId;
    }

    public void setUserOrgId(String userOrgId) {
        this.userOrgId = userOrgId;
    }
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
    public String getOrgRealationId() {
        return orgRealationId;
    }

    public void setOrgRealationId(String orgRealationId) {
        this.orgRealationId = orgRealationId;
    }
    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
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

    public String getOrgTemplate() {
        return orgTemplate;
    }

    public void setOrgTemplate(String orgTemplate) {
        this.orgTemplate = orgTemplate;
    }

    public String getTenancyId() {
        return tenancyId;
    }

    public void setTenancyId(String tenancyId) {
        this.tenancyId = tenancyId;
    }

    @Override
    public String toString() {
        return "SysUserOrg{" +
        "userOrgId=" + userOrgId +
        ", userId=" + userId +
        ", orgRealationId=" + orgRealationId +
        ", enabled=" + enabled +
        ", createdBy=" + createdBy +
        ", createdTime=" + createdTime +
        ", lastUpdatedBy=" + lastUpdatedBy +
        ", lastUpdatedTime=" + lastUpdatedTime +
        "}";
    }
}
