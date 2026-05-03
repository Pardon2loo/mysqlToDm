package ly.dms.dm.entity;

/**
 * @author wuyuhao 
 * @version 2021-01-29 
 * @exception
 */
public class CommonConstant {

	public static final String QUERY_SUCCESS = "查询成功";
	public static final String QUERY_FAILD = "查询失败";
	public static final String ADD_SUCCESS = "新建成功";
	public static final String ADD_FAILD = "新建失败";
	public static final String EDIT_SUCCESS = "编辑成功";
	public static final String EDIT_FAILD = "编辑失败";
	public static final String MAKE_SUCCESS = "制定成功";
	public static final String MAKE_FAILD = "制定失败";
	public static final String DELETE_SUCCESS = "删除成功";
	public static final String DELETE_FAILD = "删除失败";
	public static final String CHECKNAME_FAILD = "编码或者名称重复";
	public static final String AUDIT_SUCCESS = "审核成功";
	public static final String AUDIT_FAILD = "审核失败";
	public static final String REJECT_SUCCESS = "驳回成功";
	public static final String REJECT_FAILD = "驳回失败";
	public static final String APPLY_SUCCESS = "申请成功";
	public static final String APPLY_FAILD = "申请失败";
	public static final String SCRAP_SUCCESS = "报废成功";
	public static final String SCRAP_FAILD = "报废失败";
	public static final String SUBMIT_SUCCESS = "提交成功";
	public static final String SUBMIT_FAILD = "提交失败";
	public static final String SURE = "确认";
	/**
	 ** 大区信息
	 */
	public static final String BIGAREA_CODE_FAILD = "大区编码不存在";
	public static final String BIGAREA_NAME_FAILD = "大区名称不存在";
	public static final String BIGAREA_CHECKNAME_FAILD = "编码或者名称重复";

	/**
	 ** 车型配置
	 */
	public static final String CAROPTIONALID_NULL_FAILD = "选装包ID为空";
	public static final String CAROPTIONAL_REPEAT_FAILD = "选装包关系重复";
	public static final String CARINCOLORID_NULL_FAILD = "内饰色ID为空";
	public static final String CARINCOLOR_REPEAT_FAILD = "内饰色关系重复";
	public static final String CARCOLORID_NULL_FAILD = "车身色ID为空";
	public static final String CARCOLOR_REPEAT_FAILD = "车身色关系重复";
	public static final String CARSERIESCODE_FAILD = "排列顺序重复";
	public static final String INCOLOR_PRICE_FAILD = "价格不能小于零";

	/**
	 ** 区域城市仓库
	 */
	public static final String REGION_ID_ISNULL = "区域id为空";
	public static final String CITY_ID_ISNULL = "城市id为空";
	public static final String CARTYPE_NAME_FAILD = "车系已存在";
	public static final String ISINTEGER_FAILD = "排列顺序请输入有效的数字";
	public static final String DELREGIONALCITY_FAILD = "解除失败";
	public static final String DELREGIONALCITY_SUCCESS = "解除成功";

	/**
	 ** 整车销售
	 */
	public static final String SELECT_FAILED = "专营店暂无交付专员";
	public static final String DLR_FAILED = "门店ID为空";
	public static final String SELECT_PERSONNEL = "请选中要分配的专员";
	public static final String ALLOCATION_SUCCESS = "分配成功";
	public static final String ALLOCATION_FAILED = "分配失败";

	public static final String EXPORT_SUCCESS = "导出成功";
	public static final String EXPORT_FAILED = "导出失败";

	public static final String UPDATE_SUCCESS = "更新成功";
	public static final String UPDATE_FAILED = "更新失败";

	public static final String OUTHOUSE_SUCCESS = "出库成功";
	public static final String NULL_PARAM = "参数不能为空！";
	public static final String IMPORT_FAILD = "导入失败";
	public static final String IMPORT_SUCCESS = "导入成功";
	public static final String STORAGE_SUCCESS = "入库成功";

	public static final String ADELIVERY_FAILED = "新增出库表失败";
	public static final String ADELIVERYD_FAILED = "新增出库明细表失败";
	public static final String OPERATION_SUCCESS = "操作成功";
	public static final String OPERATION_FAILED = "操作失败";
	
	public static final String CAR_ONE = "1";
	public static final String CAR_TWO = "2";
	public static final String CAR_TREE = "3";
	public static final String CAR_FOUR = "4";

	/**
	 ** subsidy
	 */
	public static final String INPUT_FAILD = "录入失败";
	public static final String INPUT_SUCCESS = "录入成功";
	public static final String ADD_LOG_FAILD = "增加日志失败";
	/**
	 * 日志操作类型枚举
	 */
	public static final String AREA_AUDIT_ADOPT = "区域审核通过";
	public static final String AREA_AUDIT_REJECT = "区域审核驳回";
	public static final String HQ_AUDIT_ADOPT = "总部审核通过";
	public static final String HQ_AUDIT_REJECT = "总部审核驳回";
	public static final String AUDIT_APPLY = "资料补贴申请";
	public static final String LOG_AUDIT_ADD = "资料补贴录入";
	public static final String LOG_AUDIT_EDIT = "资料补贴补录";
	/**
	 * 魔法值
	 */
	//未配车
	public static final String ZERO_STATE = "0";
	//已配车
	public static final String FIRST_STATE = "1";
	// 资料补贴已录入
	public static final String STATUS_STATE = "2";
	// 资料补贴申请状态
	public static final String SUBSIDY_AUDIT_STATE = "3";
	// 区域审核通过状态
	public static final String AREA_AUDIT_STATE = "4";
	// 区域审核驳回状态
	public static final String AREA_REJECT_STATE = "5";
	// 总部审核通过状态
	public static final String HQ_AUDIT_STATE = "6";
	// 总部审核驳回状态
	public static final String HQ_REJECT_STATE = "7";

	public static final String HQWEEKPLAN_SURE_SUCCESS = "拆分发送成功";
	public static final String HQWEEKPLAN_SURE_FAILD = "拆分发送失败";
	public static final String HQWEEKPLAN_NO_SUCCESS = "不拆分发送成功";
	public static final String HQWEEKPLAN_NO_FAILD = "不拆分发送失败";
	public static final String SEND_SUCCESS = "发送成功";
	public static final String SEND_FAILD = "发送失败";
	public static final String BASENUM_INEXISTENCE = "基数不能为空";
	public static final String BASENUM_FAILD = "基数不能小于零";
	public static final String FLOATCEIL_INEXISTENCED = "浮动上限不能为空";
	public static final String FLOATCEIL_FAILD = "浮动上限格式不正确";
	public static final String FLOATFLOOR_INEXISTENCE = "浮动下限不能为空";
	public static final String FLOATFLOOR_FAILD = "浮动下限格式不正确";
	public static final String FLOAT_FAILD = "浮动下限不能超过100";
	public static final String SYN_SUCCESS = "同步成功";
	public static final String SYN_FAILD = "同步失败";
	public static final String DATE_NULL_FAILD = "基数或浮动上下限为空";
	public static final String SYN_NULL_FAILD = "同步数据字段存在空值";
	public static final String CAN_NOT_SYN_FAILD = "不可同步";

	/**
	 ** 销退管理
	 */
	public static final String SALE_ORDERSTATE_NOTNULL = "销售订单状态不能为空";
	public static final String SALERETURN_FAILD = "修改状态为销退-失败";
	public static final String RETURNBOOK_FAILD = "修改状态为退订-失败";
	public static final String UPDATE_ORDERTYPE_FAILD = "修改销售订单子表异常类型失败";

	// 订单开票申请
	public static final int ORDER_Billing_APPLY = 15;
	// 开票审核通过
	public static final int Billing_AUDIT_ADOPT = 16;
	// 订单已开票
	public static final int ORDER_Billing = 17;
	// 订单已交付
	public static final int ORDER_DELIVER = 18;
	// 审核通过状态
	public static final String AUDIT_STATE = "3";
	// 驳回成功状态
	public static final String REJECT_STATE = "5";
	// 销退
	public static final String SALERETURN_type = "2";
	public static final String SALERETURN_STATE = "15";
	// 退订
	public static final String RETURNBOOK_TYPE = "0";
	public static final String RETURNBOOK_STATE = "11";
	public static final String CHECKTYPE_FAILD = "销售订单退订类型为空";

	public static final String DEL_SUCCESS = "作废成功！";
	public static final String DEL_FAILED = "作废失败！";
	/**
	 * 试驾车资料上传
	 */
	public static final String UPLOAD_SUCCESS = "上传成功！";
	public static final String UPLOAD_FAILED = "上传失败！";

	/**
	 * 试驾车订单审核
	 */
	public static final String DATA_ABORT = "数据异常";
	public static final String NULL_DATA = "没有数据需要审核";
	public static final String UPDATE_TESTCAR_ORDER = "修改试驾订单主表失败";
	public static final String UPDATE_TESTCAR_ORDER_D = "修改试驾订单子表失败";
	public static final String ADD_SALE_ORDER = "添加销售订单主表失败";
	public static final String ADD_SALE_ORDER_D = "添加销售订单子表失败";

	// 用户所在门店id
	public static final String PARAM_KEY_DIRID = "dlrId";
	// 页码
	public static final String PARAM_KEY_PAGE = "page";
	// 交付地状态
	public static final String PARAM_KEY_JFD_STATE = "jfdStatus";
	public static final String NULL_DIR_ID = "当前用户没有门店！";

	/**
	 * 魔法值
	 */
	// 客户类型为公司
	public static final String CUSTTYPE_STATE = "2";

	/**
	 * 展车订单制作
	 */
	public static final String CARCONFIG_NULL_FAILD = "车型配置为空";
	public static final String TRANSFERORDERID_NULL_FAILD = "展车订单ID为空";
	public static final String UPDATECONTROLID_NULL_FAILD = "并发控制ID为空";
	public static final String CARORDER_NULL_FAILD = "展车订单车辆信息查询为空";
	public static final String EXCEL_SUCCESS = "导出成功";
	public static final String EXCEL_FAILD = "导出失败";
	public static final String CLOSE_SUCCESS = "关闭成功";
	public static final String CLOSE_FAILD = "关闭失败";
	public static final String SUPPLY_SUCCESS = "配车成功";
	public static final String SUPPLY_FAILD = "配车失败";
	public static final String RELIEVE_SUCCESS = "解配成功";
	public static final String RELIEVE_FAILD = "解配失败";
	public static final String ISSUE_SUCCESS = "发布成功";
	public static final String CANCEL_SUCCESS = "作废成功";
	public static final String SETTING_SUCCESS = "设置成功";
	public static final String CLEAR_SUCCESS = "解除成功";
	public static final String Warehouse  = "选择的城市仓库在区域仓库中已存在!";
	
	
	// 计划状态为1=待发送 	3=SCOP已确认	4=未提交 	7=门店驳回	 	8=SCOP已驳回
	public static final String STATUS_ONE = "1";
	public static final String STATUS_TWO = "2";
	public static final String STATUS_THREE = "3";
	public static final String STATUS_FOUR = "4";
	public static final String STATUS_FIVE = "5";
	public static final String STATUS_SIX = "6";
	public static final String STATUS_SEVEN = "7";
	public static final String STATUS_EIGHT = "8";

}
