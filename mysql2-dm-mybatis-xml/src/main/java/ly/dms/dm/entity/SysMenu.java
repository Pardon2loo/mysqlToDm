package ly.dms.dm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * 系统管理菜单表
 * </p>
 *
 * @author ly-busicen
 * @since 2019-07-16
 */
@TableName("t_eap_sys_menu")
public class SysMenu implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 菜单ID
     */
    @TableId("MENU_ID")
    private String menuId;

    /**
     * 父菜单ID
     */
    @TableField("PARENT_MENU_ID")
    private String parentMenuId;

    /**
     * 窗体ID
     */
    @TableField("FORM_ID")
    private String formId;

    /**
     * 菜单编号
     */
    @TableField("MENU_CODE")
    private String menuCode;

    /**
     * 菜单名称
     */
    @TableField("MENU_NAME")
    private String menuName;

    /**
     * 菜单完整路径
     */
    @TableField("MENU_FULL_NAME")
    private String menuFullName;

    /**
     * 同级排序号
     */
    @TableField("MENU_ORDER")
    private Integer menuOrder;

    /**
     * 菜单描述
     */
    @TableField("MENU_DESC")
    private String menuDesc;

    /**
     * 菜单种类
     */
    @TableField("MENU_TYPE")
    private String menuType;

    /**
     * 菜单图标
     */
    @TableField("MENU_ICON")
    private String menuIcon;

    /**
     * 菜单参数
     */
    @TableField("MENU_PARM")
    private String menuParm;

    /**
     * 状态
     */
    @TableField("ENABLED")
    private Integer enabled;

    @TableField("HELP_GUID")
    private String helpGuid;

    /**
     * 创建人
     */
    @TableField("CREATED_BY")
    private String createdBy;

    /**
     * 创建时间
     */
    @TableField("CREATED_TIME")
    private Date createdTime;

    /**
     * 最后修改人
     */
    @TableField("LAST_UPDATED_BY")
    private String lastUpdatedBy;

    /**
     * 最后修改时间
     */
    @TableField("LAST_UPDATED_TIME")
    private Date lastUpdatedTime;

    @TableField("PLATFORMTYPE")
    private Integer platformtype;

    @TableField("OPENSTYLE")
    private Integer openstyle;

    @TableField("ISAUTO_REFRESH")
    private Integer isautoRefresh;

    public String getMenuId() {
        return menuId;
    }

    public void setMenuId(String menuId) {
        this.menuId = menuId;
    }
    public String getParentMenuId() {
        return parentMenuId;
    }

    public void setParentMenuId(String parentMenuId) {
        this.parentMenuId = parentMenuId;
    }
    public String getFormId() {
        return formId;
    }

    public void setFormId(String formId) {
        this.formId = formId;
    }
    public String getMenuCode() {
        return menuCode;
    }

    public void setMenuCode(String menuCode) {
        this.menuCode = menuCode;
    }
    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }
    public String getMenuFullName() {
        return menuFullName;
    }

    public void setMenuFullName(String menuFullName) {
        this.menuFullName = menuFullName;
    }
    public Integer getMenuOrder() {
        return menuOrder;
    }

    public void setMenuOrder(Integer menuOrder) {
        this.menuOrder = menuOrder;
    }
    public String getMenuDesc() {
        return menuDesc;
    }

    public void setMenuDesc(String menuDesc) {
        this.menuDesc = menuDesc;
    }
    public String getMenuType() {
        return menuType;
    }

    public void setMenuType(String menuType) {
        this.menuType = menuType;
    }
    public String getMenuIcon() {
        return menuIcon;
    }

    public void setMenuIcon(String menuIcon) {
        this.menuIcon = menuIcon;
    }
    public String getMenuParm() {
        return menuParm;
    }

    public void setMenuParm(String menuParm) {
        this.menuParm = menuParm;
    }
    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }
    public String getHelpGuid() {
        return helpGuid;
    }

    public void setHelpGuid(String helpGuid) {
        this.helpGuid = helpGuid;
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
    public Integer getPlatformtype() {
        return platformtype;
    }

    public void setPlatformtype(Integer platformtype) {
        this.platformtype = platformtype;
    }
    public Integer getOpenstyle() {
        return openstyle;
    }

    public void setOpenstyle(Integer openstyle) {
        this.openstyle = openstyle;
    }
    public Integer getIsautoRefresh() {
        return isautoRefresh;
    }

    public void setIsautoRefresh(Integer isautoRefresh) {
        this.isautoRefresh = isautoRefresh;
    }

    @Override
    public String toString() {
        return "SysMenu{" +
        "menuId=" + menuId +
        ", parentMenuId=" + parentMenuId +
        ", formId=" + formId +
        ", menuCode=" + menuCode +
        ", menuName=" + menuName +
        ", menuFullName=" + menuFullName +
        ", menuOrder=" + menuOrder +
        ", menuDesc=" + menuDesc +
        ", menuType=" + menuType +
        ", menuIcon=" + menuIcon +
        ", menuParm=" + menuParm +
        ", enabled=" + enabled +
        ", helpGuid=" + helpGuid +
        ", createdBy=" + createdBy +
        ", createdTime=" + createdTime +
        ", lastUpdatedBy=" + lastUpdatedBy +
        ", lastUpdatedTime=" + lastUpdatedTime +
        ", platformtype=" + platformtype +
        ", openstyle=" + openstyle +
        ", isautoRefresh=" + isautoRefresh +
        "}";
    }
}
