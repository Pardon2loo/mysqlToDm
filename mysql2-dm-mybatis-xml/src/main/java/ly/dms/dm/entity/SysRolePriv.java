package ly.dms.dm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;

/**
 * <p>
 * 系统管理角色与权限关联表
 * </p>
 *
 * @author cyx
 * @since 2020-12-24
 */
@TableName("t_eap_sys_role_priv")
public class SysRolePriv implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 表ID
     */
    @TableId("TABLE_ID")
    private String tableId;

    /**
     * 角色ID
     */
    @TableField("ROLE_ID")
    private String roleId;

    /**
     * 对象ID
     */
    @TableField("OBJECT_ID")
    private String objectId;

    /**
     * 对象类型
     */
    @TableField("OBJECT_TYPE")
    private String objectType;

    @TableField("READONLY")
    private Integer readonly;

    @TableField("MENU_ID")
    private String menuId;

    public String getTableId() {
        return tableId;
    }

    public void setTableId(String tableId) {
        this.tableId = tableId;
    }
    public String getRoleId() {
        return roleId;
    }

    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }
    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }
    public String getObjectType() {
        return objectType;
    }

    public void setObjectType(String objectType) {
        this.objectType = objectType;
    }
    public Integer getReadonly() {
        return readonly;
    }

    public void setReadonly(Integer readonly) {
        this.readonly = readonly;
    }
    public String getMenuId() {
        return menuId;
    }

    public void setMenuId(String menuId) {
        this.menuId = menuId;
    }

    @Override
    public String toString() {
        return "SysRolePriv{" +
        "tableId=" + tableId +
        ", roleId=" + roleId +
        ", objectId=" + objectId +
        ", objectType=" + objectType +
        ", readonly=" + readonly +
        ", menuId=" + menuId +
        "}";
    }
}