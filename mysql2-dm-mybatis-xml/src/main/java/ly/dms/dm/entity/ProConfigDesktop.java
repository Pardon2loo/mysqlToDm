package ly.dms.dm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**s
 * <p>
 * 
 * </p>
 *
 * @author pukuim
 * @since 2020-12-23
 */
@TableName("t_prc_pro_config_desktop")
public class ProConfigDesktop implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 表ID
     */
    @TableId("TABLE_ID")
    private String tableId;

    /**
     * 用户ID
     */
    @TableField("USER_ID")
    private String userId;

    /**
     * 数据类型
     */
    @TableField("DATA_TYPE")
    private Integer dataType;

    /**
     * xml数据
     */
    @TableField("XML_STRING")
    private byte[] xmlString;

    /**
     * 密码表达式
     */
    private String pwdExpress;

    /**
     * 过期时间
     */
    private Integer usrExpires;

    /**
     * 错误次数
     */
    private Integer usrErrnums;

    /**
     * 密码表达式描述
     */
    private String pwdExpressDesc;

    /**
     * 输入次数
     */
    private Integer usrInputtimes;

    /**
     * 锁定时间
     */
    private Integer usrBlocktimes;

    /**
     * 时间戳
     */
    @TableField("_MYCAT_OP_TIME")
    private Long mycatOpTime;

    /**
     * 厂商标识ID
     */
    @TableField("OEM_ID")
    private String oemId;

    /**
     * 集团标识ID
     */
    @TableField("GROUP_ID")
    private String groupId;

    /**
     * 厂商标识
     */
    @TableField("OEM_CODE")
    private String oemCode;

    /**
     * 集团标识
     */
    @TableField("GROUP_CODE")
    private String groupCode;

    /**
     * 创建人ID
     */
    @TableField("CREATOR")
    private String creator;

    /**
     * 创建人
     */
    @TableField("CREATED_NAME")
    private String createdName;

    /**
     * 创建日期
     */
    @TableField("CREATED_DATE")
    private Date createdDate;

    /**
     * 修改人ID
     */
    @TableField("MODIFIER")
    private String modifier;

    /**
     * 修改人
     */
    @TableField("MODIFY_NAME")
    private String modifyName;

    /**
     * 最后更新日期
     */
    @TableField("LAST_UPDATED_DATE")
    private Date lastUpdatedDate;

    /**
     * 是否可用
     */
    @TableField("IS_ENABLE")
    private String isEnable;

    /**
     * 并发控制ID
     */
    @TableField("UPDATE_CONTROL_ID")
    private String updateControlId;

    public String getTableId() {
        return tableId;
    }

    public void setTableId(String tableId) {
        this.tableId = tableId;
    }
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
    public Integer getDataType() {
        return dataType;
    }

    public void setDataType(Integer dataType) {
        this.dataType = dataType;
    }
    public byte[] getXmlString() {
        return xmlString;
    }

    public void setXmlString(byte[] xmlString) {
        this.xmlString = xmlString;
    }
    public String getPwdExpress() {
        return pwdExpress;
    }

    public void setPwdExpress(String pwdExpress) {
        this.pwdExpress = pwdExpress;
    }
    public Integer getUsrExpires() {
        return usrExpires;
    }

    public void setUsrExpires(Integer usrExpires) {
        this.usrExpires = usrExpires;
    }
    public Integer getUsrErrnums() {
        return usrErrnums;
    }

    public void setUsrErrnums(Integer usrErrnums) {
        this.usrErrnums = usrErrnums;
    }
    public String getPwdExpressDesc() {
        return pwdExpressDesc;
    }

    public void setPwdExpressDesc(String pwdExpressDesc) {
        this.pwdExpressDesc = pwdExpressDesc;
    }
    public Integer getUsrInputtimes() {
        return usrInputtimes;
    }

    public void setUsrInputtimes(Integer usrInputtimes) {
        this.usrInputtimes = usrInputtimes;
    }
    public Integer getUsrBlocktimes() {
        return usrBlocktimes;
    }

    public void setUsrBlocktimes(Integer usrBlocktimes) {
        this.usrBlocktimes = usrBlocktimes;
    }
    public Long getMycatOpTime() {
        return mycatOpTime;
    }

    public void setMycatOpTime(Long mycatOpTime) {
        this.mycatOpTime = mycatOpTime;
    }
    public String getOemId() {
        return oemId;
    }

    public void setOemId(String oemId) {
        this.oemId = oemId;
    }
    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }
    public String getOemCode() {
        return oemCode;
    }

    public void setOemCode(String oemCode) {
        this.oemCode = oemCode;
    }
    public String getGroupCode() {
        return groupCode;
    }

    public void setGroupCode(String groupCode) {
        this.groupCode = groupCode;
    }
    public String getCreator() {
        return creator;
    }

    public void setCreator(String creator) {
        this.creator = creator;
    }
    public String getCreatedName() {
        return createdName;
    }

    public void setCreatedName(String createdName) {
        this.createdName = createdName;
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
    public String getModifyName() {
        return modifyName;
    }

    public void setModifyName(String modifyName) {
        this.modifyName = modifyName;
    }
    public Date getLastUpdatedDate() {
        return lastUpdatedDate;
    }

    public void setLastUpdatedDate(Date lastUpdatedDate) {
        this.lastUpdatedDate = lastUpdatedDate;
    }
    public String getIsEnable() {
        return isEnable;
    }

    public void setIsEnable(String isEnable) {
        this.isEnable = isEnable;
    }
    public String getUpdateControlId() {
        return updateControlId;
    }

    public void setUpdateControlId(String updateControlId) {
        this.updateControlId = updateControlId;
    }

    @Override
    public String toString() {
        return "ProConfigDesktop{" +
        "tableId=" + tableId +
        ", userId=" + userId +
        ", dataType=" + dataType +
        ", xmlString=" + xmlString +
        ", pwdExpress=" + pwdExpress +
        ", usrExpires=" + usrExpires +
        ", usrErrnums=" + usrErrnums +
        ", pwdExpressDesc=" + pwdExpressDesc +
        ", usrInputtimes=" + usrInputtimes +
        ", usrBlocktimes=" + usrBlocktimes +
        ", mycatOpTime=" + mycatOpTime +
        ", oemId=" + oemId +
        ", groupId=" + groupId +
        ", oemCode=" + oemCode +
        ", groupCode=" + groupCode +
        ", creator=" + creator +
        ", createdName=" + createdName +
        ", createdDate=" + createdDate +
        ", modifier=" + modifier +
        ", modifyName=" + modifyName +
        ", lastUpdatedDate=" + lastUpdatedDate +
        ", isEnable=" + isEnable +
        ", updateControlId=" + updateControlId +
        "}";
    }
}
