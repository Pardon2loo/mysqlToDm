package ly.dms.dm.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 系统管理组织表
 * </p>
 *
 * @author ly-busicen
 * @since 2020-04-11
 */
@TableName("t_eap_sys_organization")
public class UscSysOrganization implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 组织ID
     */
    @TableId("ORG_ID")
    private String orgId;

    /**
     * 上级组织ID
     */
    @TableField("PARENT_ORG_ID")
    private String parentOrgId;

    /**
     * 组织编码
     */
    @TableField("ORG_CODE")
    private String orgCode;

    /**
     * 组织名称
     */
    @TableField("ORG_NAME")
    private String orgName;

    /**
     * 同级排序
     */
    @TableField("ORG_ORDER")
    private Integer orgOrder;

    /**
     * 说明
     */
    @TableField("ORG_DESC")
    private String orgDesc;

    /**
     * 组织管理员
     */
    @TableField("ORG_ADMIN")
    private String orgAdmin;

    /**
     * 层级
     */
    @TableField("ORG_LAYER")
    private Integer orgLayer;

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
     * 父组织ID列表
     */
    @TableField("PARENT_ORG_ID_LIST")
    private String parentOrgIdList;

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

    /**
     * 0：无 1：集团 2：公司 3：部门
     */
    @TableField("ORG_TYPE")
    private Integer orgType;

    /**
     * 公司ID，冗余字段
     */
    @TableField("COMPANYID")
    private String companyid;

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

    public String getOrgId() {
        return orgId;
    }

    public void setOrgId(String orgId) {
        this.orgId = orgId;
    }
    public String getParentOrgId() {
        return parentOrgId;
    }

    public void setParentOrgId(String parentOrgId) {
        this.parentOrgId = parentOrgId;
    }
    public String getOrgCode() {
        return orgCode;
    }

    public void setOrgCode(String orgCode) {
        this.orgCode = orgCode;
    }
    public String getOrgName() {
        return orgName;
    }

    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }
    public Integer getOrgOrder() {
        return orgOrder;
    }

    public void setOrgOrder(Integer orgOrder) {
        this.orgOrder = orgOrder;
    }
    public String getOrgDesc() {
        return orgDesc;
    }

    public void setOrgDesc(String orgDesc) {
        this.orgDesc = orgDesc;
    }
    public String getOrgAdmin() {
        return orgAdmin;
    }

    public void setOrgAdmin(String orgAdmin) {
        this.orgAdmin = orgAdmin;
    }
    public Integer getOrgLayer() {
        return orgLayer;
    }

    public void setOrgLayer(Integer orgLayer) {
        this.orgLayer = orgLayer;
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
    public String getParentOrgIdList() {
        return parentOrgIdList;
    }

    public void setParentOrgIdList(String parentOrgIdList) {
        this.parentOrgIdList = parentOrgIdList;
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
    public Integer getOrgType() {
        return orgType;
    }

    public void setOrgType(Integer orgType) {
        this.orgType = orgType;
    }
    public String getCompanyid() {
        return companyid;
    }

    public void setCompanyid(String companyid) {
        this.companyid = companyid;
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
        return "SysOrganization{" +
        "orgId=" + orgId +
        ", parentOrgId=" + parentOrgId +
        ", orgCode=" + orgCode +
        ", orgName=" + orgName +
        ", orgOrder=" + orgOrder +
        ", orgDesc=" + orgDesc +
        ", orgAdmin=" + orgAdmin +
        ", orgLayer=" + orgLayer +
        ", enabled=" + enabled +
        ", builtIn=" + builtIn +
        ", parentOrgIdList=" + parentOrgIdList +
        ", createdBy=" + createdBy +
        ", createdTime=" + createdTime +
        ", lastUpdatedBy=" + lastUpdatedBy +
        ", lastUpdatedTime=" + lastUpdatedTime +
        ", orgType=" + orgType +
        ", companyid=" + companyid +
        ", attribute1=" + attribute1 +
        ", attribute2=" + attribute2 +
        ", attribute3=" + attribute3 +
        ", attribute4=" + attribute4 +
        ", attribute5=" + attribute5 +
        "}";
    }
}

