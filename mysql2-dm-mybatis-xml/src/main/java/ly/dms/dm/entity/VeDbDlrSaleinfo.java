package ly.dms.dm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * <p>
 * 专营店账户资金单
 * </p>
 *
 * @author ly-busicen
 * @since 2019-07-16
 */
@TableName("t_orc_ve_db_dlr_saleinfo")
public class VeDbDlrSaleinfo implements Serializable {

   

    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	/**
     * 专营店ID
     */
    @TableId("DLR_ID")
    private String dlrId;

    /**
     * 专营店编码
     */
    @TableField("DLR_CODE")
    private String dlrCode;

    /**
     * 专营店简称
     */
    @TableField("DLR_SHORT_NAME")
    private String dlrShortName;

    /**
     * 销售等级
     */
    @TableField("SALE_GRADE")
    private String saleGrade;

    /**
     * 专营店店铺搬入L/T
     */
    @TableField("DLR_MOVE_LT")
    private String dlrMoveLt;

    /**
     * 专营店纳车准备L/T
     */
    @TableField("DLR_ACC_PRE_LT")
    private String dlrAccPreLt;

    /**
     * 配板方式
     */
    @TableField("DIS_BOARD_METHOD")
    private String disBoardMethod;

    /**
     * 最大采购额度设置状态
     */
    @TableField("MAX_PUR_SETTING")
    private String maxPurSetting;

    /**
     * 最大采购额度
     */
    @TableField("MAX_PUR_AMOUNT")
    private BigDecimal maxPurAmount;

    /**
     * 转订单状态
     */
    @TableField("CHANGE_ORDER_STATUS")
    private String changeOrderStatus;

    /**
     * 转订单状态说明
     */
    @TableField("CHANGE_ORDER_DESC")
    private String changeOrderDesc;

    /**
     * 出货指示状态
     */
    @TableField("CAROUT_STATUS")
    private String caroutStatus;

    /**
     * 出货指示状态说明
     */
    @TableField("CAROUT_DESC")
    private String caroutDesc;

    /**
     * 增值税号
     */
    @TableField("TAX_NO")
    private String taxNo;

    /**
     * 注册编号
     */
    @TableField("REGISTER_NO")
    private String registerNo;

    /**
     * 开户银行
     */
    @TableField("INV_BANK")
    private String invBank;

    /**
     * 开户银行帐号
     */
    @TableField("INV_ACCOUNT")
    private String invAccount;

    /**
     * 开票名称
     */
    @TableField("INV_NAME")
    private String invName;

    /**
     * 开票地址
     */
    @TableField("INV_ADDR")
    private String invAddr;

    /**
     * 输入金额总价
     */
    @TableField("INPUT_TOTA")
    private BigDecimal inputTota;

    /**
     * 输出金额总价
     */
    @TableField("OUTPUT_TOTAL")
    private BigDecimal outputTotal;

    /**
     * 剩余钱款
     */
    @TableField("REMAIN_AMOUNT")
    private BigDecimal remainAmount;

    /**
     * 信用额度
     */
    @TableField("CREDIT_LIMIT")
    private BigDecimal creditLimit;

    /**
     * 冻结的保证金总额
     */
    @TableField("BAIL")
    private BigDecimal bail;

    /**
     * 东风信用证信用额度
     */
    @TableField("DFDLC_CREDIT_LIMIT")
    private BigDecimal dfdlcCreditLimit;

    /**
     * 东风信用证冻结保证金额
     */
    @TableField("DFDLC_BAIL")
    private BigDecimal dfdlcBail;

    /**
     * 东风信用证打款金额
     */
    @TableField("DFDLC_FIN_AMOUNT")
    private BigDecimal dfdlcFinAmount;

    /**
     * 东风信用证扣除金额
     */
    @TableField("DFDLC_DEDU_AMONUT")
    private BigDecimal dfdlcDeduAmonut;

    /**
     * DNAF还款金额
     */
    @TableField("DNAF_REPAY_AMOUNT")
    private BigDecimal dnafRepayAmount;

    /**
     * DNAF额度
     */
    @TableField("DNAF_BALANCE")
    private BigDecimal dnafBalance;

    /**
     * DNAF可用额度
     */
    @TableField("DNAF_CANUSE_BALANCE")
    private BigDecimal dnafCanuseBalance;

    /**
     * DNAF信用状态
     */
    @TableField("DNAF_CREDIT_STATUS")
    private String dnafCreditStatus;

    /**
     * DNAF信用额度
     */
    @TableField("DNAF_CREDIT_LIMIT")
    private BigDecimal dnafCreditLimit;

    /**
     * DNAF临时额度
     */
    @TableField("DNAF_TEMP_LIMIT")
    private BigDecimal dnafTempLimit;

    /**
     * DNAF临时额度过期时间
     */
    @TableField("DNAF_TEMP_LIMIT_OVERDUE")
    private Date dnafTempLimitOverdue;

    /**
     * DNAF欠款金额
     */
    @TableField("DNAF_ARREARAGE")
    private BigDecimal dnafArrearage;

    /**
     * DNAF信用额度更新时间
     */
    @TableField("DNAF_CREDIT_UPDATE_TIME")
    private Date dnafCreditUpdateTime;

    /**
     * DNAF冻结保证资金
     */
    @TableField("DNAF_BAIL")
    private BigDecimal dnafBail;

    /**
     * 在线保证金
     */
    @TableField("ONLINE_BAIL")
    private BigDecimal onlineBail;

    /**
     * 免息信用额度
     */
    @TableField("FREE_REMAIN_AMOUNT")
    private BigDecimal freeRemainAmount;

    /**
     * 免息已用金额
     */
    @TableField("FREE_USED_AMOUNT")
    private BigDecimal freeUsedAmount;

    /**
     * 免息冻结保证资金
     */
    @TableField("FREE_BAIL")
    private BigDecimal freeBail;

    /**
     * 开票电话
     */
    @TableField("INVOICE_PHONE")
    private String invoicePhone;

    /**
     * 试乘试驾类型:1:大店,2:小店
     */
    @TableField("DRIVE_TYPE")
    private String driveType;

    /**
     * 备注
     */
    @TableField("REMARK")
    private String remark;
    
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
     * 创建人
     */
    @TableField("CREATOR")
    private String creator;

    /**
     * 创建人姓名
     */
    @TableField("CREATED_NAME")
    private String createdName;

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
     * 修改人姓名
     */
    @TableField("MODIFY_NAME")
    private String modifyName;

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
     * 扩展字段1
     */
    @TableField("COLUMN1")
    private String column1;

    /**
     * 扩展字段2
     */
    @TableField("COLUMN2")
    private String column2;

    /**
     * 扩展字段3
     */
    @TableField("COLUMN3")
    private String column3;

    /**
     * 扩展字段4
     */
    @TableField("COLUMN4")
    private String column4;

    /**
     * 扩展字段5
     */
    @TableField("COLUMN5")
    private String column5;

    /**
     * 扩展字段6
     */
    @TableField("COLUMN6")
    private String column6;

    /**
     * 扩展字段7
     */
    @TableField("COLUMN7")
    private String column7;

    /**
     * 扩展字段8
     */
    @TableField("COLUMN8")
    private String column8;

    /**
     * 扩展字段9
     */
    @TableField("COLUMN9")
    private String column9;

    /**
     * 扩展字段10
     */
    @TableField("COLUMN10")
    private String column10;
    
  

    

	public String getRemark() {
		return remark;
	}

	public void setRemark(String remark) {
		this.remark = remark;
	}

	public String getDlrId() {
        return dlrId;
    }

    public void setDlrId(String dlrId) {
        this.dlrId = dlrId;
    }
    public String getDlrCode() {
        return dlrCode;
    }

    public void setDlrCode(String dlrCode) {
        this.dlrCode = dlrCode;
    }
    public String getDlrShortName() {
        return dlrShortName;
    }

    public void setDlrShortName(String dlrShortName) {
        this.dlrShortName = dlrShortName;
    }
    public String getSaleGrade() {
        return saleGrade;
    }

    public void setSaleGrade(String saleGrade) {
        this.saleGrade = saleGrade;
    }
    public String getDlrMoveLt() {
        return dlrMoveLt;
    }

    public void setDlrMoveLt(String dlrMoveLt) {
        this.dlrMoveLt = dlrMoveLt;
    }
    public String getDlrAccPreLt() {
        return dlrAccPreLt;
    }

    public void setDlrAccPreLt(String dlrAccPreLt) {
        this.dlrAccPreLt = dlrAccPreLt;
    }
    public String getDisBoardMethod() {
        return disBoardMethod;
    }

    public void setDisBoardMethod(String disBoardMethod) {
        this.disBoardMethod = disBoardMethod;
    }
    public String getMaxPurSetting() {
        return maxPurSetting;
    }

    public void setMaxPurSetting(String maxPurSetting) {
        this.maxPurSetting = maxPurSetting;
    }
    public BigDecimal getMaxPurAmount() {
        return maxPurAmount;
    }

    public void setMaxPurAmount(BigDecimal maxPurAmount) {
        this.maxPurAmount = maxPurAmount;
    }
    public String getChangeOrderStatus() {
        return changeOrderStatus;
    }

    public void setChangeOrderStatus(String changeOrderStatus) {
        this.changeOrderStatus = changeOrderStatus;
    }
    public String getChangeOrderDesc() {
        return changeOrderDesc;
    }

    public void setChangeOrderDesc(String changeOrderDesc) {
        this.changeOrderDesc = changeOrderDesc;
    }
    public String getCaroutStatus() {
        return caroutStatus;
    }

    public void setCaroutStatus(String caroutStatus) {
        this.caroutStatus = caroutStatus;
    }
    public String getCaroutDesc() {
        return caroutDesc;
    }

    public void setCaroutDesc(String caroutDesc) {
        this.caroutDesc = caroutDesc;
    }
    public String getTaxNo() {
        return taxNo;
    }

    public void setTaxNo(String taxNo) {
        this.taxNo = taxNo;
    }
    public String getRegisterNo() {
        return registerNo;
    }

    public void setRegisterNo(String registerNo) {
        this.registerNo = registerNo;
    }
    public String getInvBank() {
        return invBank;
    }

    public void setInvBank(String invBank) {
        this.invBank = invBank;
    }
    public String getInvAccount() {
        return invAccount;
    }

    public void setInvAccount(String invAccount) {
        this.invAccount = invAccount;
    }
    public String getInvName() {
        return invName;
    }

    public void setInvName(String invName) {
        this.invName = invName;
    }
    public String getInvAddr() {
        return invAddr;
    }

    public void setInvAddr(String invAddr) {
        this.invAddr = invAddr;
    }
    public BigDecimal getInputTota() {
        return inputTota;
    }

    public void setInputTota(BigDecimal inputTota) {
        this.inputTota = inputTota;
    }
    public BigDecimal getOutputTotal() {
        return outputTotal;
    }

    public void setOutputTotal(BigDecimal outputTotal) {
        this.outputTotal = outputTotal;
    }
    public BigDecimal getRemainAmount() {
        return remainAmount;
    }

    public void setRemainAmount(BigDecimal remainAmount) {
        this.remainAmount = remainAmount;
    }
    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }
    public BigDecimal getBail() {
        return bail;
    }

    public void setBail(BigDecimal bail) {
        this.bail = bail;
    }
    public BigDecimal getDfdlcCreditLimit() {
        return dfdlcCreditLimit;
    }

    public void setDfdlcCreditLimit(BigDecimal dfdlcCreditLimit) {
        this.dfdlcCreditLimit = dfdlcCreditLimit;
    }
    public BigDecimal getDfdlcBail() {
        return dfdlcBail;
    }

    public void setDfdlcBail(BigDecimal dfdlcBail) {
        this.dfdlcBail = dfdlcBail;
    }
    public BigDecimal getDfdlcFinAmount() {
        return dfdlcFinAmount;
    }

    public void setDfdlcFinAmount(BigDecimal dfdlcFinAmount) {
        this.dfdlcFinAmount = dfdlcFinAmount;
    }
    public BigDecimal getDfdlcDeduAmonut() {
        return dfdlcDeduAmonut;
    }

    public void setDfdlcDeduAmonut(BigDecimal dfdlcDeduAmonut) {
        this.dfdlcDeduAmonut = dfdlcDeduAmonut;
    }
    public BigDecimal getDnafRepayAmount() {
        return dnafRepayAmount;
    }

    public void setDnafRepayAmount(BigDecimal dnafRepayAmount) {
        this.dnafRepayAmount = dnafRepayAmount;
    }
    public BigDecimal getDnafBalance() {
        return dnafBalance;
    }

    public void setDnafBalance(BigDecimal dnafBalance) {
        this.dnafBalance = dnafBalance;
    }
    public BigDecimal getDnafCanuseBalance() {
        return dnafCanuseBalance;
    }

    public void setDnafCanuseBalance(BigDecimal dnafCanuseBalance) {
        this.dnafCanuseBalance = dnafCanuseBalance;
    }
    public String getDnafCreditStatus() {
        return dnafCreditStatus;
    }

    public void setDnafCreditStatus(String dnafCreditStatus) {
        this.dnafCreditStatus = dnafCreditStatus;
    }
    public BigDecimal getDnafCreditLimit() {
        return dnafCreditLimit;
    }

    public void setDnafCreditLimit(BigDecimal dnafCreditLimit) {
        this.dnafCreditLimit = dnafCreditLimit;
    }
    public BigDecimal getDnafTempLimit() {
        return dnafTempLimit;
    }

    public void setDnafTempLimit(BigDecimal dnafTempLimit) {
        this.dnafTempLimit = dnafTempLimit;
    }
    public Date getDnafTempLimitOverdue() {
        return dnafTempLimitOverdue;
    }

    public void setDnafTempLimitOverdue(Date dnafTempLimitOverdue) {
        this.dnafTempLimitOverdue = dnafTempLimitOverdue;
    }
    public BigDecimal getDnafArrearage() {
        return dnafArrearage;
    }

    public void setDnafArrearage(BigDecimal dnafArrearage) {
        this.dnafArrearage = dnafArrearage;
    }
    public Date getDnafCreditUpdateTime() {
        return dnafCreditUpdateTime;
    }

    public void setDnafCreditUpdateTime(Date dnafCreditUpdateTime) {
        this.dnafCreditUpdateTime = dnafCreditUpdateTime;
    }
    public BigDecimal getDnafBail() {
        return dnafBail;
    }

    public void setDnafBail(BigDecimal dnafBail) {
        this.dnafBail = dnafBail;
    }
    public BigDecimal getOnlineBail() {
        return onlineBail;
    }

    public void setOnlineBail(BigDecimal onlineBail) {
        this.onlineBail = onlineBail;
    }
    public BigDecimal getFreeRemainAmount() {
        return freeRemainAmount;
    }

    public void setFreeRemainAmount(BigDecimal freeRemainAmount) {
        this.freeRemainAmount = freeRemainAmount;
    }
    public BigDecimal getFreeUsedAmount() {
        return freeUsedAmount;
    }

    public void setFreeUsedAmount(BigDecimal freeUsedAmount) {
        this.freeUsedAmount = freeUsedAmount;
    }
    public BigDecimal getFreeBail() {
        return freeBail;
    }

    public void setFreeBail(BigDecimal freeBail) {
        this.freeBail = freeBail;
    }
    public String getInvoicePhone() {
        return invoicePhone;
    }

    public void setInvoicePhone(String invoicePhone) {
        this.invoicePhone = invoicePhone;
    }
    public String getDriveType() {
        return driveType;
    }

    public void setDriveType(String driveType) {
        this.driveType = driveType;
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
    public String getColumn1() {
        return column1;
    }

    public void setColumn1(String column1) {
        this.column1 = column1;
    }
    public String getColumn2() {
        return column2;
    }

    public void setColumn2(String column2) {
        this.column2 = column2;
    }
    public String getColumn3() {
        return column3;
    }

    public void setColumn3(String column3) {
        this.column3 = column3;
    }
    public String getColumn4() {
        return column4;
    }

    public void setColumn4(String column4) {
        this.column4 = column4;
    }
    public String getColumn5() {
        return column5;
    }

    public void setColumn5(String column5) {
        this.column5 = column5;
    }
    public String getColumn6() {
        return column6;
    }

    public void setColumn6(String column6) {
        this.column6 = column6;
    }
    public String getColumn7() {
        return column7;
    }

    public void setColumn7(String column7) {
        this.column7 = column7;
    }
    public String getColumn8() {
        return column8;
    }

    public void setColumn8(String column8) {
        this.column8 = column8;
    }
    public String getColumn9() {
        return column9;
    }

    public void setColumn9(String column9) {
        this.column9 = column9;
    }
    public String getColumn10() {
        return column10;
    }

    public void setColumn10(String column10) {
        this.column10 = column10;
    }

    @Override
	public String toString() {
		return "VeDbDlrSaleinfo [dlrId=" + dlrId + ", dlrCode=" + dlrCode + ", dlrShortName=" + dlrShortName
				+ ", saleGrade=" + saleGrade + ", dlrMoveLt=" + dlrMoveLt + ", dlrAccPreLt=" + dlrAccPreLt
				+ ", disBoardMethod=" + disBoardMethod + ", maxPurSetting=" + maxPurSetting + ", maxPurAmount="
				+ maxPurAmount + ", changeOrderStatus=" + changeOrderStatus + ", changeOrderDesc=" + changeOrderDesc
				+ ", caroutStatus=" + caroutStatus + ", caroutDesc=" + caroutDesc + ", taxNo=" + taxNo + ", registerNo="
				+ registerNo + ", invBank=" + invBank + ", invAccount=" + invAccount + ", invName=" + invName
				+ ", invAddr=" + invAddr + ", inputTota=" + inputTota + ", outputTotal=" + outputTotal
				+ ", remainAmount=" + remainAmount + ", creditLimit=" + creditLimit + ", bail=" + bail
				+ ", dfdlcCreditLimit=" + dfdlcCreditLimit + ", dfdlcBail=" + dfdlcBail + ", dfdlcFinAmount="
				+ dfdlcFinAmount + ", dfdlcDeduAmonut=" + dfdlcDeduAmonut + ", dnafRepayAmount=" + dnafRepayAmount
				+ ", dnafBalance=" + dnafBalance + ", dnafCanuseBalance=" + dnafCanuseBalance + ", dnafCreditStatus="
				+ dnafCreditStatus + ", dnafCreditLimit=" + dnafCreditLimit + ", dnafTempLimit=" + dnafTempLimit
				+ ", dnafTempLimitOverdue=" + dnafTempLimitOverdue + ", dnafArrearage=" + dnafArrearage
				+ ", dnafCreditUpdateTime=" + dnafCreditUpdateTime + ", dnafBail=" + dnafBail + ", onlineBail="
				+ onlineBail + ", freeRemainAmount=" + freeRemainAmount + ", freeUsedAmount=" + freeUsedAmount
				+ ", freeBail=" + freeBail + ", invoicePhone=" + invoicePhone + ", driveType=" + driveType
				+ ", mycatOpTime=" + mycatOpTime + ", oemId=" + oemId + ", groupId=" + groupId + ", oemCode=" + oemCode
				+ ", groupCode=" + groupCode + ", creator=" + creator + ", createdName=" + createdName
				+ ", createdDate=" + createdDate + ", modifier=" + modifier + ", modifyName=" + modifyName
				+ ", lastUpdatedDate=" + lastUpdatedDate + ", isEnable=" + isEnable + ", sdpUserId=" + sdpUserId
				+ ", sdpOrgId=" + sdpOrgId + ", updateControlId=" + updateControlId + ", column1=" + column1
				+ ", column2=" + column2 + ", column3=" + column3 + ", column4=" + column4 + ", column5=" + column5
				+ ", column6=" + column6 + ", column7=" + column7 + ", column8=" + column8 + ", column9=" + column9
				+ ", column10=" + column10 + ", remark=" + remark + "]";
	}
}
