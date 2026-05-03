package ly.dms.dm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * 场景发送明细定义表
 * </p>
 *
 * @author ly-busicen
 * @since 2019-07-18
 */
@TableName("t_prc_mds_sys_scene_setting_d")
public class MdsSysSceneSettingD implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 场景明细ID
     */
    @TableId("SCENE_DETAIL_ID")
    private String sceneDetailId;

    /**
     * 收件人
     */
    @TableField("RECEIVER")
    private String receiver;

    /**
     * 收件类型  收件类型(0代表用户,1代表员工)
     */
    @TableField("RECEIVER_TYPE")
    private String receiverType;

    /**
     * 收件对象
     */
    @TableField("RECEIVE_OBJ")
    private String receiveObj;

    /**
     * 扩展属性1
     */
    @TableField("ATTRIBUTE1")
    private String attribute1;

    /**
     * 扩展属性2
     */
    @TableField("ATTRIBUTE2")
    private String attribute2;

    /**
     * 扩展属性3
     */
    @TableField("ATTRIBUTE3")
    private String attribute3;

    /**
     * 扩展属性4
     */
    @TableField("ATTRIBUTE4")
    private String attribute4;

    /**
     * 扩展属性5
     */
    @TableField("ATTRIBUTE5")
    private String attribute5;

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
     * 最后更新人员
     */
    @TableField("MODIFIER")
    private String modifier;

    /**
     * 最后更新时间
     */
    @TableField("LAST_UPDATED_DATE")
    private Date lastUpdatedDate;

    /**
     * 是否可用
     */
    @TableField("IS_ENABLE")
    private String isEnable;

    /**
     * SDP用户ID
     */
    @TableField("SDP_USER_ID")
    private String sdpUserId;

    /**
     * SDP组织ID
     */
    @TableField("SDP_ORG_ID")
    private String sdpOrgId;

    /**
     * 并发控制字段
     */
    @TableField("UPDATE_CONTROL_ID")
    private String updateControlId;

    /**
     * 时间戳
     */
    @TableField("_MYCAT_OP_TIME")
    private Long mycatOpTime;
    
    /**
     * 厂商标识ID
     */
    @TableField(value="OEM_ID",fill=FieldFill.INSERT_UPDATE)
    private String oemId;



    /**
     * 集团标识
     */
    @TableField(value="GROUP_CODE",fill=FieldFill.INSERT_UPDATE)
    private String groupCode;

    public String getOemId() {
		return oemId;
	}

	public void setOemId(String oemId) {
		this.oemId = oemId;
	}

	public String getGroupCode() {
		return groupCode;
	}

	public void setGroupCode(String groupCode) {
		this.groupCode = groupCode;
	}

	public String getSceneDetailId() {
        return sceneDetailId;
    }

    public void setSceneDetailId(String sceneDetailId) {
        this.sceneDetailId = sceneDetailId;
    }
    public String getReceiver() {
        return receiver;
    }

    public void setReceiver(String receiver) {
        this.receiver = receiver;
    }
    public String getReceiverType() {
        return receiverType;
    }

    public void setReceiverType(String receiverType) {
        this.receiverType = receiverType;
    }
    public String getReceiveObj() {
        return receiveObj;
    }

    public void setReceiveObj(String receiveObj) {
        this.receiveObj = receiveObj;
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
    public String getIsEnable() {
        return isEnable;
    }

    public void setIsEnable(String isEnable) {
        this.isEnable = isEnable;
    }
    public String getSdpUserId() {
        return sdpUserId;
    }

    public void setSdpUserId(String sdpUserId) {
        this.sdpUserId = sdpUserId;
    }
    public String getSdpOrgId() {
        return sdpOrgId;
    }

    public void setSdpOrgId(String sdpOrgId) {
        this.sdpOrgId = sdpOrgId;
    }
    public String getUpdateControlId() {
        return updateControlId;
    }

    public void setUpdateControlId(String updateControlId) {
        this.updateControlId = updateControlId;
    }
    public Long getMycatOpTime() {
        return mycatOpTime;
    }

    public void setMycatOpTime(Long mycatOpTime) {
        this.mycatOpTime = mycatOpTime;
    }

    @Override
    public String toString() {
        return "MdsSysSceneSettingD{" +
        "sceneDetailId=" + sceneDetailId +
        ", receiver=" + receiver +
        ", receiverType=" + receiverType +
        ", receiveObj=" + receiveObj +
        ", attribute1=" + attribute1 +
        ", attribute2=" + attribute2 +
        ", attribute3=" + attribute3 +
        ", attribute4=" + attribute4 +
        ", attribute5=" + attribute5 +
        ", creator=" + creator +
        ", createdDate=" + createdDate +
        ", modifier=" + modifier +
        ", lastUpdatedDate=" + lastUpdatedDate +
        ", isEnable=" + isEnable +
        ", sdpUserId=" + sdpUserId +
        ", sdpOrgId=" + sdpOrgId +
        ", updateControlId=" + updateControlId +
        ", mycatOpTime=" + mycatOpTime +
        "}";
    }
}

