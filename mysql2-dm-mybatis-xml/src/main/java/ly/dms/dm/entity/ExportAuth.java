package ly.dms.dm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * 菜单导出权限表
 * </p>
 *
 * @author ly-busicen
 * @since 2020-05-05
 */
@TableName("t_usc_export_auth")
public class ExportAuth implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 权限ID
     */
    @TableId("AUTH_ID")
    private String authId;

    /**
     * 对象类型
     */
    @TableField("OBJ_TYPE")
    private String objType;

    /**
     * 对象类型名称
     */
    @TableField("OBJ_TYPE_NAME")
    private String objTypeName;

    /**
     * 对象ID
     */
    @TableField("OBJ_ID")
    private String objId;

    /**
     * 对象名称
     */
    @TableField("OBJ_NAME")
    private String objName;

    /**
     * 菜单ID
     */
    @TableField("MENU_ID")
    private String menuId;

    /**
     * 是否导出权限控制
     */
    @TableField("EXP_FLAG")
    private String expFlag;

    /**
     * 是否脱敏控制
     */
    @TableField("SENSE_FLAG")
    private String senseFlag;

    /**
     * 是否有效
     */
    @TableField("IS_ENABLE")
    private String isEnable;

    /**
     * 创建人
     */
    @TableField("CREATOR")
    private String creator;

    /**
     * 创建时间
     */
    @TableField("CREATED_DATE")
    private Date createdDate;

    /**
     * 修改人
     */
    @TableField("MODIFIER")
    private String modifier;

    /**
     * 修改时间
     */
    @TableField("LAST_UPDATED_DATE")
    private Date lastUpdatedDate;

    public String getAuthId() {
        return authId;
    }

    public void setAuthId(String authId) {
        this.authId = authId;
    }
    public String getObjType() {
        return objType;
    }

    public void setObjType(String objType) {
        this.objType = objType;
    }
    public String getObjTypeName() {
        return objTypeName;
    }

    public void setObjTypeName(String objTypeName) {
        this.objTypeName = objTypeName;
    }
    public String getObjId() {
        return objId;
    }

    public void setObjId(String objId) {
        this.objId = objId;
    }
    public String getObjName() {
        return objName;
    }

    public void setObjName(String objName) {
        this.objName = objName;
    }
    public String getMenuId() {
        return menuId;
    }

    public void setMenuId(String menuId) {
        this.menuId = menuId;
    }
    public String getExpFlag() {
        return expFlag;
    }

    public void setExpFlag(String expFlag) {
        this.expFlag = expFlag;
    }
    public String getSenseFlag() {
        return senseFlag;
    }

    public void setSenseFlag(String senseFlag) {
        this.senseFlag = senseFlag;
    }
    public String getIsEnable() {
        return isEnable;
    }

    public void setIsEnable(String isEnable) {
        this.isEnable = isEnable;
    }
    public String getCreator() {
        return creator;
    }

    public void setCreator(String creator) {
        this.creator = creator;
    }
    public Date getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Date createdDate) {
        this.createdDate = createdDate;
    }
    public String getModifier() {
        return modifier;
    }

    public void setModifier(String modifier) {
        this.modifier = modifier;
    }
    public Date getLastUpdatedDate() {
        return lastUpdatedDate;
    }

    public void setLastUpdatedDate(Date lastUpdatedDate) {
        this.lastUpdatedDate = lastUpdatedDate;
    }

    @Override
    public String toString() {
        return "ExportAuth{" +
        "authId=" + authId +
        ", objType=" + objType +
        ", objTypeName=" + objTypeName +
        ", objId=" + objId +
        ", objName=" + objName +
        ", menuId=" + menuId +
        ", expFlag=" + expFlag +
        ", senseFlag=" + senseFlag +
        ", isEnable=" + isEnable +
        ", creator=" + creator +
        ", createdDate=" + createdDate +
        ", modifier=" + modifier +
        ", lastUpdatedDate=" + lastUpdatedDate +
        "}";
    }
}

