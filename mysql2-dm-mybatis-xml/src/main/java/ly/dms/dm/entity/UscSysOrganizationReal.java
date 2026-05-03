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
 * @since 2020-04-11
 */
@TableName("t_eap_sys_organization_real")
public class UscSysOrganizationReal implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("ORG_REALATION_ID")
    private String orgRealationId;

    @TableField("ORG_ID")
    private String orgId;

    @TableField("PARENT_ORG_REALATION_ID")
    private String parentOrgRealationId;

    @TableField("ORG_NAME")
    private String orgName;

    @TableField("ORG_CODE")
    private String orgCode;

    @TableField("ORG_RELATION_CODE")
    private String orgRelationCode;

    @TableField("ORG_REALATION_TYPE")
    private String orgRealationType;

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

    @TableField("ORG_SAVE_TYPE")
    private String orgSaveType;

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

    public String getOrgRealationId() {
        return orgRealationId;
    }

    public void setOrgRealationId(String orgRealationId) {
        this.orgRealationId = orgRealationId;
    }
    public String getOrgId() {
        return orgId;
    }

    public void setOrgId(String orgId) {
        this.orgId = orgId;
    }
    public String getParentOrgRealationId() {
        return parentOrgRealationId;
    }

    public void setParentOrgRealationId(String parentOrgRealationId) {
        this.parentOrgRealationId = parentOrgRealationId;
    }
    public String getOrgName() {
        return orgName;
    }

    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }
    public String getOrgCode() {
        return orgCode;
    }

    public void setOrgCode(String orgCode) {
        this.orgCode = orgCode;
    }
    public String getOrgRelationCode() {
        return orgRelationCode;
    }

    public void setOrgRelationCode(String orgRelationCode) {
        this.orgRelationCode = orgRelationCode;
    }
    public String getOrgRealationType() {
        return orgRealationType;
    }

    public void setOrgRealationType(String orgRealationType) {
        this.orgRealationType = orgRealationType;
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
    public String getOrgSaveType() {
        return orgSaveType;
    }

    public void setOrgSaveType(String orgSaveType) {
        this.orgSaveType = orgSaveType;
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

    @Override
    public String toString() {
        return "SysOrganizationReal{" +
        "orgRealationId=" + orgRealationId +
        ", orgId=" + orgId +
        ", parentOrgRealationId=" + parentOrgRealationId +
        ", orgName=" + orgName +
        ", orgCode=" + orgCode +
        ", orgRelationCode=" + orgRelationCode +
        ", orgRealationType=" + orgRealationType +
        ", enabled=" + enabled +
        ", createdBy=" + createdBy +
        ", createdTime=" + createdTime +
        ", lastUpdatedBy=" + lastUpdatedBy +
        ", lastUpdatedTime=" + lastUpdatedTime +
        ", orgSaveType=" + orgSaveType +
        ", attribute1=" + attribute1 +
        ", attribute2=" + attribute2 +
        ", attribute3=" + attribute3 +
        ", attribute4=" + attribute4 +
        ", attribute5=" + attribute5 +
        "}";
    }
}
