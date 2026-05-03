package ly.dms.dm.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author ly-busicen
 * @since 2019-07-23
 */
@TableName("t_eap_sys_role_org")
public class SysRoleOrg implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("ROLE_ORG_ID")
    private String roleOrgId;

    @TableField("ROLE_ID")
    private String roleId;

    @TableField("ORG_REALATION_ID")
    private String orgRealationId;

    @TableField("ROLE_ORG_TYPE")
    private String roleOrgType;

    @TableField("ENABLED")
    private Integer enabled;

    @TableField("CREATED_BY")
    private String createdBy;

    @TableField("CREATED_TIME")
    private LocalDateTime createdTime;

    @TableField("LAST_UPDATED_BY")
    private String lastUpdatedBy;

    @TableField("LAST_UPDATED_TIME")
    private LocalDateTime lastUpdatedTime;

    @TableField("ORG_REALATION_TYPE")
    private String orgRealationType;

    public String getRoleOrgId() {
        return roleOrgId;
    }

    public void setRoleOrgId(String roleOrgId) {
        this.roleOrgId = roleOrgId;
    }
    public String getRoleId() {
        return roleId;
    }

    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }
    public String getOrgRealationId() {
        return orgRealationId;
    }

    public void setOrgRealationId(String orgRealationId) {
        this.orgRealationId = orgRealationId;
    }
    public String getRoleOrgType() {
        return roleOrgType;
    }

    public void setRoleOrgType(String roleOrgType) {
        this.roleOrgType = roleOrgType;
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
    public String getOrgRealationType() {
        return orgRealationType;
    }

    public void setOrgRealationType(String orgRealationType) {
        this.orgRealationType = orgRealationType;
    }

    @Override
    public String toString() {
        return "SysRoleOrg{" +
        "roleOrgId=" + roleOrgId +
        ", roleId=" + roleId +
        ", orgRealationId=" + orgRealationId +
        ", roleOrgType=" + roleOrgType +
        ", enabled=" + enabled +
        ", createdBy=" + createdBy +
        ", createdTime=" + createdTime +
        ", lastUpdatedBy=" + lastUpdatedBy +
        ", lastUpdatedTime=" + lastUpdatedTime +
        ", orgRealationType=" + orgRealationType +
        "}";
    }
}
