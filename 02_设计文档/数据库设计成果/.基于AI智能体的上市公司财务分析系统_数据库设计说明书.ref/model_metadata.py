# -*- coding: utf-8 -*-
"""Single source of truth for the database design deliverables."""

DESIGN_DATE = "2026-11-25"
DATABASE_NAME = "financial_analysis"


def f(name, type_, comment, null=False, default=None, pk=False, auto=False,
      fk=None, on_delete=None, index=False, on_update=False):
    return {
        "name": name, "type": type_, "comment": comment, "null": null,
        "default": default, "pk": pk, "auto": auto, "fk": fk,
        "on_delete": on_delete, "index": index, "on_update": on_update,
    }


def pk(name, comment):
    return f(name, "BIGINT", comment, pk=True, auto=True)


def created_at():
    return f("created_at", "DATETIME", "创建时间", default="CURRENT_TIMESTAMP")


def updated_at():
    return f("updated_at", "DATETIME", "更新时间", default="CURRENT_TIMESTAMP", on_update=True)


def table(domain, name, comment, description, fields, uniques=None, indexes=None, checks=None):
    return {
        "domain": domain, "name": name, "comment": comment,
        "description": description, "fields": fields,
        "uniques": uniques or [], "indexes": indexes or [], "checks": checks or [],
    }


TABLES = [
    table("系统与权限", "sys_role", "系统角色表", "定义管理员、财务分析师、普通用户和数据管理员的角色边界。", [
        f("role_code", "VARCHAR(16)", "角色编码", pk=True),
        f("role_name", "VARCHAR(32)", "角色名称"),
        f("description", "VARCHAR(255)", "角色权限说明", null=True),
        f("status", "TINYINT", "状态：1启用，0停用", default="1"),
        created_at(), updated_at(),
    ], uniques=[("uk_sys_role_name", ["role_name"])], checks=[("chk_sys_role_status", "status IN (0,1)")]),

    table("系统与权限", "sys_user", "系统用户表", "保存登录账号、个人资料、角色与安全状态；密码仅保存加盐哈希。", [
        pk("user_id", "用户主键"),
        f("username", "VARCHAR(64)", "登录账号"),
        f("password_hash", "VARCHAR(255)", "密码哈希（BCrypt等加盐哈希）"),
        f("real_name", "VARCHAR(64)", "用户姓名", null=True),
        f("role_code", "VARCHAR(16)", "角色编码", fk="sys_role.role_code", index=True),
        f("department", "VARCHAR(64)", "所属部门", null=True),
        f("email", "VARCHAR(128)", "电子邮箱", null=True),
        f("phone", "VARCHAR(32)", "手机号码", null=True),
        f("status", "TINYINT", "状态：1正常，0停用", default="1", index=True),
        f("fail_count", "SMALLINT", "连续登录失败次数，仅记录不锁定", default="0"),
        f("last_login_at", "DATETIME", "最近登录时间", null=True),
        f("password_changed_at", "DATETIME", "密码最近修改时间", null=True),
        created_at(), updated_at(),
    ], uniques=[("uk_sys_user_username", ["username"]), ("uk_sys_user_email", ["email"]), ("uk_sys_user_phone", ["phone"])],
       checks=[("chk_sys_user_status", "status IN (0,1)"), ("chk_sys_user_fail_count", "fail_count >= 0")]),

    table("公司档案", "company_info", "上市公司信息表", "维护可被分析的上市公司档案及固定行业口径；有报告的公司只允许停用。", [
        pk("company_id", "公司主键"),
        f("stock_code", "VARCHAR(16)", "证券代码"),
        f("company_name", "VARCHAR(128)", "公司名称"),
        f("industry_code", "VARCHAR(32)", "所属行业编码"),
        f("industry_name", "VARCHAR(64)", "所属行业名称"),
        f("listing_board", "VARCHAR(32)", "上市板块", null=True),
        f("listing_date", "DATE", "上市日期", null=True),
        f("registered_address", "VARCHAR(255)", "注册地址", null=True),
        f("main_business", "VARCHAR(500)", "主营业务，上限500字", null=True),
        f("report_cycle", "VARCHAR(16)", "报告披露周期", default="'年报'"),
        f("status", "TINYINT", "状态：1正常，0停用", default="1", index=True),
        f("remark", "VARCHAR(500)", "备注", null=True),
        created_at(), updated_at(),
    ], uniques=[("uk_company_stock_code", ["stock_code"])],
       indexes=[("idx_company_industry", ["industry_code"])],
       checks=[("chk_company_status", "status IN (0,1)")]),

    table("系统与权限", "sys_user_preference", "用户偏好表", "保存个人中心与分析、通知相关的用户偏好，每个用户一条记录。", [
        f("user_id", "BIGINT", "用户主键", pk=True, fk="sys_user.user_id", on_delete="CASCADE"),
        f("default_company_id", "BIGINT", "默认公司", null=True, fk="company_info.company_id", on_delete="SET NULL"),
        f("default_start_year", "SMALLINT", "默认起始年度", null=True),
        f("default_end_year", "SMALLINT", "默认结束年度", null=True),
        f("analysis_display_mode", "VARCHAR(32)", "自定义分析展示方式", null=True),
        f("notify_inapp", "TINYINT", "站内消息开关，站内消息必达", default="1"),
        f("notify_email", "TINYINT", "邮件提醒开关", default="0"),
        f("notify_sms", "TINYINT", "短信提醒开关", default="0"),
        updated_at(),
    ], checks=[
        ("chk_user_pref_years", "(default_start_year IS NULL OR default_start_year BETWEEN 1900 AND 2100) AND (default_end_year IS NULL OR default_end_year BETWEEN 1900 AND 2100) AND (default_start_year IS NULL OR default_end_year IS NULL OR default_start_year <= default_end_year)"),
        ("chk_user_pref_channels", "notify_inapp = 1 AND notify_email IN (0,1) AND notify_sms IN (0,1)")
    ]),

    table("公司档案", "company_year_scope", "公司数据覆盖范围表", "维护公司各年度应覆盖的三大报表范围，是数据完整度计算的分母来源。", [
        pk("scope_id", "覆盖范围主键"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="RESTRICT"),
        f("report_year", "SMALLINT", "覆盖年度"),
        f("require_bs", "TINYINT", "是否需要资产负债表", default="1"),
        f("require_is", "TINYINT", "是否需要利润表", default="1"),
        f("require_cf", "TINYINT", "是否需要现金流量表", default="1"),
        created_at(), updated_at(),
    ], uniques=[("uk_company_scope_year", ["company_id", "report_year"])],
       checks=[("chk_company_scope_year", "report_year BETWEEN 1900 AND 2100"),
               ("chk_company_scope_flags", "require_bs IN (0,1) AND require_is IN (0,1) AND require_cf IN (0,1)")]),

    table("公司档案", "user_company_follow", "用户关注公司表", "保存工作台关注公司列表，实现用户与公司多对多关系。", [
        pk("follow_id", "关注主键"),
        f("user_id", "BIGINT", "用户主键", fk="sys_user.user_id", on_delete="CASCADE"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="CASCADE"),
        f("sort_no", "INT", "展示顺序", default="0"),
        created_at(),
    ], uniques=[("uk_user_company_follow", ["user_id", "company_id"])]),

    table("系统与权限", "sys_dict", "系统数据字典表", "保存指标分类等可维护枚举；本期行业固定20项由应用枚举，不强制落入字典。", [
        pk("dict_id", "字典主键"),
        f("dict_type", "VARCHAR(32)", "字典类型编码"),
        f("item_code", "VARCHAR(64)", "字典项编码"),
        f("item_name", "VARCHAR(128)", "字典项名称"),
        f("sort_no", "INT", "排序号", default="0"),
        f("status", "TINYINT", "状态：1启用，0停用", default="1"),
        f("remark", "VARCHAR(255)", "备注", null=True),
        created_at(), updated_at(),
    ], uniques=[("uk_sys_dict_type_item", ["dict_type", "item_code"])],
       indexes=[("idx_sys_dict_type_status", ["dict_type", "status"])],
       checks=[("chk_sys_dict_status", "status IN (0,1)")]),

    table("系统与权限", "sys_param", "系统参数表", "统一保存评分权重、预警阈值、导入限制和会话参数，并记录修改原因。", [
        pk("param_id", "参数主键"),
        f("param_key", "VARCHAR(64)", "参数编码"),
        f("param_name", "VARCHAR(128)", "参数名称"),
        f("param_value", "TEXT", "参数值"),
        f("param_type", "VARCHAR(16)", "参数类型：STRING/NUMBER/BOOLEAN/JSON", default="'STRING'"),
        f("value_min", "DECIMAL(18,4)", "允许最小值", null=True),
        f("value_max", "DECIMAL(18,4)", "允许最大值", null=True),
        f("description", "VARCHAR(500)", "参数含义与取值说明", null=True),
        f("update_reason", "VARCHAR(500)", "最近修改原因", null=True),
        f("updated_by", "BIGINT", "最近修改人", null=True, fk="sys_user.user_id", on_delete="SET NULL"),
        created_at(), updated_at(),
    ], uniques=[("uk_sys_param_key", ["param_key"])],
       checks=[("chk_sys_param_type", "param_type IN ('STRING','NUMBER','BOOLEAN','JSON')")]),

    table("系统与权限", "sys_log", "系统操作日志表", "记录登录、导入、参数修改和分析任务等关键操作；日志只增不删。", [
        pk("log_id", "日志主键"),
        f("user_id", "BIGINT", "操作用户", null=True, fk="sys_user.user_id", on_delete="SET NULL"),
        f("module_code", "VARCHAR(32)", "功能模块编码"),
        f("operation", "VARCHAR(128)", "操作名称"),
        f("request_method", "VARCHAR(8)", "请求方法", null=True),
        f("request_uri", "VARCHAR(255)", "请求地址", null=True),
        f("request_params", "TEXT", "请求参数摘要，敏感字段须脱敏", null=True),
        f("biz_type", "VARCHAR(32)", "关联业务类型", null=True),
        f("biz_id", "VARCHAR(64)", "关联业务主键", null=True),
        f("old_value", "TEXT", "变更前值", null=True),
        f("new_value", "TEXT", "变更后值", null=True),
        f("ip_address", "VARCHAR(64)", "来源IP", null=True),
        f("user_agent", "VARCHAR(500)", "客户端信息", null=True),
        f("result_status", "VARCHAR(16)", "结果：SUCCESS/FAILED", default="'SUCCESS'", index=True),
        f("error_message", "TEXT", "失败原因", null=True),
        created_at(),
    ], indexes=[("idx_sys_log_user_time", ["user_id", "created_at"]), ("idx_sys_log_biz", ["biz_type", "biz_id"])],
       checks=[("chk_sys_log_result", "result_status IN ('SUCCESS','FAILED')")]),

    table("报告与导入", "import_batch", "财务报告导入批次表", "记录一次导入的进度、成功失败统计及错误报告位置。", [
        pk("batch_id", "导入批次主键"),
        f("batch_no", "VARCHAR(40)", "导入批次编号"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="RESTRICT"),
        f("report_year", "SMALLINT", "导入年度"),
        f("operator_id", "BIGINT", "操作人", fk="sys_user.user_id", on_delete="RESTRICT"),
        f("status", "VARCHAR(20)", "状态：PENDING/PARSING/PARTIAL_SUCCESS/SUCCESS/FAILED", default="'PENDING'", index=True),
        f("total_rows", "INT", "总行数", default="0"),
        f("success_rows", "INT", "成功行数", default="0"),
        f("failed_rows", "INT", "失败行数", default="0"),
        f("error_report_path", "VARCHAR(500)", "错误报告文件路径", null=True),
        f("started_at", "DATETIME", "开始时间", null=True),
        f("completed_at", "DATETIME", "完成时间", null=True),
        created_at(),
    ], uniques=[("uk_import_batch_no", ["batch_no"])],
       indexes=[("idx_import_batch_company_year", ["company_id", "report_year", "created_at"])],
       checks=[("chk_import_batch_year", "report_year BETWEEN 1900 AND 2100"),
               ("chk_import_batch_status", "status IN ('PENDING','PARSING','PARTIAL_SUCCESS','SUCCESS','FAILED')"),
               ("chk_import_batch_rows", "total_rows >= 0 AND success_rows >= 0 AND failed_rows >= 0 AND success_rows + failed_rows <= total_rows")]),

    table("报告与导入", "financial_report", "财务报告主表", "统一保存三大报表的报告日期、期间、口径、来源文件与归档状态；长表模型的报告头。", [
        pk("report_id", "报告主键"),
        f("batch_id", "BIGINT", "导入批次", null=True, fk="import_batch.batch_id", on_delete="SET NULL"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="RESTRICT"),
        f("report_date", "DATE", "报告截止日期"),
        f("report_year", "SMALLINT", "报告年度"),
        f("report_type", "VARCHAR(16)", "期间类型：Q1/H1/Q3/ANNUAL"),
        f("statement_type", "VARCHAR(8)", "报表类型：BS资产负债表/IS利润表/CF现金流量表"),
        f("report_scope", "VARCHAR(16)", "报表口径：UNKNOWN/CONSOLIDATED/PARENT", default="'UNKNOWN'"),
        f("value_basis", "VARCHAR(16)", "数值口径：POINT时点/CUMULATIVE累计"),
        f("data_status", "TINYINT", "数据状态：0草稿，1已归档", default="0", index=True),
        f("unit", "VARCHAR(16)", "默认金额单位", default="'元'"),
        f("source_file_name", "VARCHAR(255)", "来源文件名", null=True),
        f("source_file_path", "VARCHAR(500)", "来源文件路径", null=True),
        f("source_file_hash", "CHAR(64)", "来源文件SHA-256", null=True),
        f("version_no", "INT", "数据版本号", default="1"),
        f("imported_by", "BIGINT", "导入人", null=True, fk="sys_user.user_id", on_delete="SET NULL"),
        f("archived_at", "DATETIME", "归档时间", null=True),
        created_at(), updated_at(),
    ], uniques=[("uk_financial_report_official", ["company_id", "statement_type", "report_date", "report_scope"])],
       indexes=[("idx_report_company_year", ["company_id", "report_year", "statement_type"]),
                ("idx_report_batch", ["batch_id"])],
       checks=[("chk_financial_report_year", "report_year BETWEEN 1900 AND 2100"),
               ("chk_financial_report_type", "report_type IN ('Q1','H1','Q3','ANNUAL')"),
               ("chk_financial_report_statement", "statement_type IN ('BS','IS','CF')"),
               ("chk_financial_report_scope", "report_scope IN ('UNKNOWN','CONSOLIDATED','PARENT')"),
               ("chk_financial_report_basis", "(statement_type = 'BS' AND value_basis = 'POINT') OR (statement_type IN ('IS','CF') AND value_basis = 'CUMULATIVE')"),
               ("chk_financial_report_status", "data_status IN (0,1)"),
               ("chk_financial_report_version", "version_no >= 1")]),

    table("报告与导入", "import_error", "导入失败行明细表", "逐行保存导入失败位置、原始数据和失败原因，支持部分成功与错误报告下载。", [
        pk("error_id", "错误主键"),
        f("batch_id", "BIGINT", "导入批次", fk="import_batch.batch_id", on_delete="CASCADE"),
        f("report_id", "BIGINT", "关联报告", null=True, fk="financial_report.report_id", on_delete="SET NULL"),
        f("source_row_no", "INT", "源文件行号，标题行可为0"),
        f("source_column_no", "SMALLINT", "源数据列号，B列为2", null=True),
        f("field_name", "VARCHAR(128)", "出错字段或科目", null=True),
        f("error_code", "VARCHAR(32)", "错误编码", null=True),
        f("error_message", "VARCHAR(1000)", "失败原因"),
        f("raw_data", "JSON", "原始行数据JSON", null=True),
        created_at(),
    ], indexes=[("idx_import_error_batch_row", ["batch_id", "source_row_no"])],
       checks=[("chk_import_error_row", "source_row_no >= 0"), ("chk_import_error_col", "source_column_no IS NULL OR source_column_no >= 2")]),

    table("报告与导入", "report_validation", "报表质量校验结果表", "保存强校验和预警校验结果；差异只记录和告警，不自动修改源数据。", [
        pk("validation_id", "校验结果主键"),
        f("batch_id", "BIGINT", "导入批次", null=True, fk="import_batch.batch_id", on_delete="SET NULL"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="RESTRICT"),
        f("report_date", "DATE", "校验报告日期"),
        f("primary_report_id", "BIGINT", "主报告", null=True, fk="financial_report.report_id", on_delete="SET NULL"),
        f("related_report_id", "BIGINT", "关联报告", null=True, fk="financial_report.report_id", on_delete="SET NULL"),
        f("rule_code", "VARCHAR(64)", "校验规则编码"),
        f("rule_name", "VARCHAR(128)", "校验规则名称"),
        f("rule_level", "VARCHAR(8)", "规则级别：ERROR强校验/WARNING预警"),
        f("validation_status", "VARCHAR(16)", "结果：PASSED/FAILED/SKIPPED"),
        f("expected_amount", "DECIMAL(20,4)", "期望金额", null=True),
        f("actual_amount", "DECIMAL(20,4)", "实际金额", null=True),
        f("difference_amount", "DECIMAL(20,4)", "差异金额", null=True),
        f("message", "VARCHAR(1000)", "校验说明", null=True),
        created_at(),
    ], indexes=[("idx_validation_company_date", ["company_id", "report_date"]), ("idx_validation_rule_status", ["rule_code", "validation_status"])],
       checks=[("chk_validation_level", "rule_level IN ('ERROR','WARNING')"),
               ("chk_validation_status", "validation_status IN ('PASSED','FAILED','SKIPPED')")]),

    table("报告与导入", "statement_item_def", "报表科目定义表", "维护三大报表标准行项目、层级、来源顺序和默认单位；空标题行也可定义。", [
        pk("item_def_id", "科目定义主键"),
        f("statement_type", "VARCHAR(8)", "适用报表：BS/IS/CF"),
        f("item_code", "VARCHAR(40)", "标准科目编码"),
        f("item_name", "VARCHAR(128)", "标准科目名称"),
        f("parent_code", "VARCHAR(40)", "父级标准科目编码", null=True),
        f("item_level", "TINYINT", "科目层级", default="1"),
        f("section_name", "VARCHAR(128)", "报表分部名称", null=True),
        f("source_row_no", "INT", "源模板行号", null=True),
        f("display_order", "SMALLINT", "展示顺序"),
        f("default_unit", "VARCHAR(16)", "默认单位", default="'元'"),
        f("value_semantics", "VARCHAR(16)", "数值语义：AMOUNT金额/PER_SHARE每股"),
        f("is_section", "TINYINT", "是否空标题行", default="0"),
        f("is_total", "TINYINT", "是否合计或净额行", default="0"),
        f("status", "TINYINT", "状态：1启用，0停用", default="1"),
        created_at(), updated_at(),
    ], uniques=[("uk_statement_item_code", ["statement_type", "item_code"])],
       indexes=[("idx_statement_item_order", ["statement_type", "display_order"])],
       checks=[("chk_statement_item_type", "statement_type IN ('BS','IS','CF')"),
               ("chk_statement_item_semantics", "value_semantics IN ('AMOUNT','PER_SHARE')"),
               ("chk_statement_item_flags", "is_section IN (0,1) AND is_total IN (0,1) AND status IN (0,1)"),
               ("chk_statement_item_level", "item_level >= 1")]),

    table("报告与导入", "report_item", "财务报表科目明细表", "按报告和科目保存长表事实数据；金额空值不填0，并保留来源行列和质量状态。", [
        pk("item_id", "科目明细主键"),
        f("report_id", "BIGINT", "关联报告", fk="financial_report.report_id", on_delete="CASCADE"),
        f("item_def_id", "BIGINT", "标准科目定义", fk="statement_item_def.item_def_id", on_delete="RESTRICT"),
        f("item_code", "VARCHAR(40)", "科目编码快照"),
        f("item_name", "VARCHAR(128)", "科目名称快照"),
        f("parent_code", "VARCHAR(40)", "父级科目编码快照", null=True),
        f("item_level", "TINYINT", "科目层级快照", default="1"),
        f("amount", "DECIMAL(20,4)", "原始金额或每股数值，空白保持NULL", null=True),
        f("unit", "VARCHAR(16)", "金额单位或元/股", default="'元'"),
        f("report_year", "SMALLINT", "报告年度"),
        f("source_row_no", "INT", "源文件行号"),
        f("source_column_no", "SMALLINT", "源数据列号，B列为2"),
        f("source", "VARCHAR(255)", "数据来源文件或说明", null=True),
        f("quality_status", "VARCHAR(16)", "质量状态：VALID/EMPTY/INVALID/WARNING", default="'VALID'"),
        created_at(),
    ], uniques=[("uk_report_item_fact", ["report_id", "item_def_id"])],
       indexes=[("idx_report_item_code_year", ["item_code", "report_year"]), ("idx_report_item_quality", ["quality_status"])],
       checks=[("chk_report_item_year", "report_year BETWEEN 1900 AND 2100"),
               ("chk_report_item_level", "item_level >= 1"),
               ("chk_report_item_source", "source_row_no >= 0 AND source_column_no >= 2"),
               ("chk_report_item_quality", "quality_status IN ('VALID','EMPTY','INVALID','WARNING')")]),

    table("指标与预警", "financial_indicator", "财务指标数据表", "保存按统一公式计算的期间指标，支持看板、趋势、评分和AI引用。", [
        pk("indicator_id", "指标主键"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="RESTRICT"),
        f("report_date", "DATE", "指标对应报告日期"),
        f("report_year", "SMALLINT", "报告年度"),
        f("report_type", "VARCHAR(16)", "期间类型：Q1/H1/Q3/ANNUAL"),
        f("report_scope", "VARCHAR(16)", "报表口径", default="'UNKNOWN'"),
        f("indicator_code", "VARCHAR(40)", "指标编码"),
        f("indicator_name", "VARCHAR(64)", "指标名称"),
        f("indicator_value", "DECIMAL(20,6)", "指标值，无法计算时为NULL", null=True),
        f("unit", "VARCHAR(16)", "单位：%、倍、次等", null=True),
        f("calc_formula", "VARCHAR(500)", "计算公式与口径", null=True),
        f("calc_version", "VARCHAR(16)", "计算模型版本", default="'v1.0'"),
        f("calc_status", "VARCHAR(16)", "计算状态：SUCCESS/FAILED", default="'SUCCESS'"),
        f("calculated_at", "DATETIME", "计算完成时间", null=True),
        created_at(),
    ], uniques=[("uk_financial_indicator_period", ["company_id", "indicator_code", "report_date", "report_scope"])],
       indexes=[("idx_indicator_trend", ["company_id", "indicator_code", "report_type", "report_date"]),
                ("idx_indicator_year", ["report_year", "indicator_code"])],
       checks=[("chk_indicator_year", "report_year BETWEEN 1900 AND 2100"),
               ("chk_indicator_report_type", "report_type IN ('Q1','H1','Q3','ANNUAL')"),
               ("chk_indicator_scope", "report_scope IN ('UNKNOWN','CONSOLIDATED','PARENT')"),
               ("chk_indicator_status", "calc_status IN ('SUCCESS','FAILED')")]),

    table("指标与预警", "indicator_alert", "异常指标预警表", "保存阈值触发的预警、规则快照和处理状态；已读通知不取消预警。", [
        pk("alert_id", "预警主键"),
        f("indicator_id", "BIGINT", "财务指标", fk="financial_indicator.indicator_id", on_delete="CASCADE"),
        f("param_id", "BIGINT", "阈值参数", null=True, fk="sys_param.param_id", on_delete="SET NULL"),
        f("alert_level", "VARCHAR(16)", "预警级别：INFO/WARNING/CRITICAL", default="'WARNING'"),
        f("threshold_value", "DECIMAL(20,6)", "触发时阈值", null=True),
        f("actual_value", "DECIMAL(20,6)", "触发时指标值", null=True),
        f("rule_snapshot", "JSON", "触发时规则快照", null=True),
        f("alert_message", "VARCHAR(1000)", "预警说明，不含投资建议"),
        f("alert_status", "VARCHAR(16)", "状态：PENDING/ACKNOWLEDGED/RESOLVED", default="'PENDING'", index=True),
        f("triggered_at", "DATETIME", "触发时间", default="CURRENT_TIMESTAMP"),
        f("handled_by", "BIGINT", "处理人", null=True, fk="sys_user.user_id", on_delete="SET NULL"),
        f("handled_at", "DATETIME", "处理时间", null=True),
        created_at(),
    ], indexes=[("idx_alert_indicator", ["indicator_id"]), ("idx_alert_status_time", ["alert_status", "triggered_at"])],
       checks=[("chk_alert_level", "alert_level IN ('INFO','WARNING','CRITICAL')"),
               ("chk_alert_status", "alert_status IN ('PENDING','ACKNOWLEDGED','RESOLVED')")]),

    table("分析与对话", "analysis_plan", "自定义分析方案表", "保存用户的分析公司、年度区间、共享范围和方案说明。", [
        pk("plan_id", "方案主键"),
        f("user_id", "BIGINT", "创建人", fk="sys_user.user_id", on_delete="CASCADE"),
        f("company_id", "BIGINT", "默认分析公司", null=True, fk="company_info.company_id", on_delete="SET NULL"),
        f("plan_name", "VARCHAR(64)", "方案名称"),
        f("plan_desc", "VARCHAR(500)", "方案描述", null=True),
        f("year_start", "SMALLINT", "起始年度", null=True),
        f("year_end", "SMALLINT", "结束年度", null=True),
        f("share_scope", "TINYINT", "共享范围：0私有，1共享", default="0"),
        created_at(), updated_at(),
    ], indexes=[("idx_analysis_plan_user", ["user_id", "updated_at"])],
       checks=[("chk_analysis_plan_years", "(year_start IS NULL OR year_start BETWEEN 1900 AND 2100) AND (year_end IS NULL OR year_end BETWEEN 1900 AND 2100) AND (year_start IS NULL OR year_end IS NULL OR year_start <= year_end)"),
               ("chk_analysis_plan_share", "share_scope IN (0,1)")]),

    table("分析与对话", "analysis_plan_indicator", "分析方案指标表", "将方案与指标集合规范化关联，替代逗号分隔的指标ID字符串。", [
        pk("plan_item_id", "方案指标主键"),
        f("plan_id", "BIGINT", "分析方案", fk="analysis_plan.plan_id", on_delete="CASCADE"),
        f("indicator_code", "VARCHAR(40)", "指标编码"),
        f("display_order", "SMALLINT", "展示顺序", default="1"),
        created_at(),
    ], uniques=[("uk_analysis_plan_indicator", ["plan_id", "indicator_code"])],
       checks=[("chk_plan_indicator_order", "display_order >= 1")]),

    table("分析与对话", "analysis_task", "分析任务表", "统一管理SQL或Hadoop分析任务的排队、执行、失败重试与取消状态。", [
        pk("task_id", "任务主键"),
        f("task_no", "VARCHAR(40)", "任务编号"),
        f("user_id", "BIGINT", "发起人", fk="sys_user.user_id", on_delete="CASCADE"),
        f("plan_id", "BIGINT", "分析方案", null=True, fk="analysis_plan.plan_id", on_delete="SET NULL"),
        f("company_id", "BIGINT", "分析公司", fk="company_info.company_id", on_delete="RESTRICT"),
        f("task_type", "VARCHAR(32)", "任务类型：CUSTOM/PROFITABILITY/OVERALL/COMPARE/SCORE"),
        f("year_start", "SMALLINT", "起始年度"),
        f("year_end", "SMALLINT", "结束年度"),
        f("engine_type", "VARCHAR(16)", "执行引擎：SQL/HADOOP", default="'SQL'"),
        f("engine_job_id", "VARCHAR(128)", "外部引擎作业ID", null=True),
        f("status", "VARCHAR(16)", "状态：DRAFT/QUEUED/RUNNING/SUCCESS/FAILED/CANCELLED", default="'DRAFT'", index=True),
        f("progress", "DECIMAL(5,2)", "执行进度百分比", default="0"),
        f("retry_count", "INT", "已重试次数", default="0"),
        f("error_message", "TEXT", "失败原因", null=True),
        f("started_at", "DATETIME", "开始时间", null=True),
        f("finished_at", "DATETIME", "完成时间", null=True),
        created_at(),
    ], uniques=[("uk_analysis_task_no", ["task_no"])],
       indexes=[("idx_analysis_task_user_time", ["user_id", "created_at"]), ("idx_analysis_task_company", ["company_id", "year_start", "year_end"])],
       checks=[("chk_analysis_task_years", "year_start BETWEEN 1900 AND 2100 AND year_end BETWEEN 1900 AND 2100 AND year_start <= year_end"),
               ("chk_analysis_task_engine", "engine_type IN ('SQL','HADOOP')"),
               ("chk_analysis_task_status", "status IN ('DRAFT','QUEUED','RUNNING','SUCCESS','FAILED','CANCELLED')"),
               ("chk_analysis_task_progress", "progress BETWEEN 0 AND 100"), ("chk_analysis_task_retry", "retry_count >= 0")]),

    table("分析与对话", "analysis_result", "分析结果表", "保存任务产生的指标结果、结构化来源、图表数据与文本结论。", [
        pk("result_id", "结果主键"),
        f("task_id", "BIGINT", "分析任务", fk="analysis_task.task_id", on_delete="CASCADE"),
        f("plan_id", "BIGINT", "分析方案", null=True, fk="analysis_plan.plan_id", on_delete="SET NULL"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="RESTRICT"),
        f("indicator_id", "BIGINT", "关联指标", null=True, fk="financial_indicator.indicator_id", on_delete="SET NULL"),
        f("report_date", "DATE", "结果对应报告日期", null=True),
        f("report_year", "SMALLINT", "报告年度", null=True),
        f("indicator_code", "VARCHAR(40)", "指标编码", null=True),
        f("indicator_value", "DECIMAL(20,6)", "指标结果值", null=True),
        f("result_type", "VARCHAR(32)", "结果类型：CUSTOM/PROFITABILITY/OVERALL/COMPARE/SCORE", default="'CUSTOM'"),
        f("result_json", "JSON", "图表、评分明细与结构化来源引用JSON", null=True),
        f("conclusion_text", "TEXT", "文本结论摘要", null=True),
        created_at(),
    ], indexes=[("idx_analysis_result_task", ["task_id"]), ("idx_analysis_result_company_year", ["company_id", "report_year"])],
       checks=[("chk_analysis_result_year", "report_year IS NULL OR report_year BETWEEN 1900 AND 2100"),
               ("chk_analysis_result_type", "result_type IN ('CUSTOM','PROFITABILITY','OVERALL','COMPARE','SCORE')")]),

    table("分析与对话", "analysis_report", "分析报告表", "记录按模板生成的分析报告文件，满足报告导出与历史留档需求。", [
        pk("report_file_id", "分析报告主键"),
        f("task_id", "BIGINT", "关联分析任务", null=True, fk="analysis_task.task_id", on_delete="SET NULL"),
        f("user_id", "BIGINT", "生成人", fk="sys_user.user_id", on_delete="RESTRICT"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="RESTRICT"),
        f("year_start", "SMALLINT", "起始年度", null=True),
        f("year_end", "SMALLINT", "结束年度", null=True),
        f("template_code", "VARCHAR(32)", "报告模板编码"),
        f("file_path", "VARCHAR(500)", "导出文件路径", null=True),
        f("file_format", "VARCHAR(8)", "文件格式：WORD/PDF/EXCEL", null=True),
        created_at(),
    ], indexes=[("idx_analysis_report_user_time", ["user_id", "created_at"])],
       checks=[("chk_analysis_report_years", "(year_start IS NULL OR year_start BETWEEN 1900 AND 2100) AND (year_end IS NULL OR year_end BETWEEN 1900 AND 2100) AND (year_start IS NULL OR year_end IS NULL OR year_start <= year_end)"),
               ("chk_analysis_report_format", "file_format IS NULL OR file_format IN ('WORD','PDF','EXCEL')")]),

    table("分析与对话", "comparison_view", "多公司对比视图表", "保存可复用的多公司、同指标、同年度区间对比配置。", [
        pk("view_id", "对比视图主键"),
        f("user_id", "BIGINT", "创建人", fk="sys_user.user_id", on_delete="CASCADE"),
        f("view_name", "VARCHAR(64)", "视图名称"),
        f("indicator_code", "VARCHAR(40)", "对比指标编码"),
        f("year_start", "SMALLINT", "起始年度"),
        f("year_end", "SMALLINT", "结束年度"),
        created_at(), updated_at(),
    ], indexes=[("idx_comparison_view_user", ["user_id", "updated_at"])],
       checks=[("chk_comparison_view_years", "year_start BETWEEN 1900 AND 2100 AND year_end BETWEEN 1900 AND 2100 AND year_start <= year_end")]),

    table("分析与对话", "comparison_view_company", "对比视图公司表", "保存对比视图中的2至5家公司及展示顺序，由应用校验公司数量。", [
        pk("view_company_id", "视图公司主键"),
        f("view_id", "BIGINT", "对比视图", fk="comparison_view.view_id", on_delete="CASCADE"),
        f("company_id", "BIGINT", "公司主键", fk="company_info.company_id", on_delete="CASCADE"),
        f("display_order", "SMALLINT", "展示顺序"),
        created_at(),
    ], uniques=[("uk_comparison_view_company", ["view_id", "company_id"]), ("uk_comparison_view_order", ["view_id", "display_order"])],
       checks=[("chk_comparison_company_order", "display_order BETWEEN 1 AND 5")]),

    table("分析与对话", "chat_session", "智能助手会话表", "保存用户对话上下文、数据范围和是否加入历史会话的标记。", [
        pk("session_id", "会话主键"),
        f("session_no", "VARCHAR(40)", "会话编号"),
        f("user_id", "BIGINT", "所属用户", fk="sys_user.user_id", on_delete="CASCADE"),
        f("company_id", "BIGINT", "默认数据公司", null=True, fk="company_info.company_id", on_delete="SET NULL"),
        f("title", "VARCHAR(128)", "会话标题"),
        f("year_start", "SMALLINT", "数据起始年度", null=True),
        f("year_end", "SMALLINT", "数据结束年度", null=True),
        f("is_saved", "TINYINT", "是否保存到历史会话：0否，1是", default="0", index=True),
        f("message_count", "INT", "消息轮次统计", default="0"),
        f("last_message_at", "DATETIME", "最近消息时间", null=True),
        created_at(), updated_at(),
    ], uniques=[("uk_chat_session_no", ["session_no"])],
       indexes=[("idx_chat_session_user_history", ["user_id", "is_saved", "last_message_at"])],
       checks=[("chk_chat_session_years", "(year_start IS NULL OR year_start BETWEEN 1900 AND 2100) AND (year_end IS NULL OR year_end BETWEEN 1900 AND 2100) AND (year_start IS NULL OR year_end IS NULL OR year_start <= year_end)"),
               ("chk_chat_session_saved", "is_saved IN (0,1)"), ("chk_chat_session_count", "message_count >= 0")]),

    table("分析与对话", "chat_message", "智能助手消息表", "保存用户问题、AI纯文本回答及生成状态，消息按用户会话隔离。", [
        pk("message_id", "消息主键"),
        f("session_id", "BIGINT", "所属会话", fk="chat_session.session_id", on_delete="CASCADE"),
        f("sequence_no", "INT", "会话内消息序号"),
        f("message_role", "VARCHAR(16)", "消息角色：USER/ASSISTANT/SYSTEM"),
        f("content", "TEXT", "消息纯文本内容"),
        f("generation_status", "VARCHAR(16)", "生成状态：STREAMING/SUCCESS/FAILED", default="'SUCCESS'"),
        f("model_name", "VARCHAR(64)", "模型名称", null=True),
        f("error_message", "TEXT", "生成失败原因", null=True),
        created_at(),
    ], uniques=[("uk_chat_message_sequence", ["session_id", "sequence_no"])],
       checks=[("chk_chat_message_role", "message_role IN ('USER','ASSISTANT','SYSTEM')"),
               ("chk_chat_message_status", "generation_status IN ('STREAMING','SUCCESS','FAILED')"),
               ("chk_chat_message_sequence", "sequence_no >= 1")]),

    table("分析与对话", "chat_source", "智能助手来源引用表", "结构化记录AI回答引用的报表科目、指标或年报正文，保证来源可追溯。", [
        pk("source_id", "来源引用主键"),
        f("message_id", "BIGINT", "AI消息", fk="chat_message.message_id", on_delete="CASCADE"),
        f("source_type", "VARCHAR(20)", "来源类型：REPORT_ITEM/INDICATOR/REPORT_TEXT"),
        f("report_id", "BIGINT", "来源报告", null=True, fk="financial_report.report_id", on_delete="SET NULL"),
        f("report_item_id", "BIGINT", "来源科目明细", null=True, fk="report_item.item_id", on_delete="SET NULL"),
        f("indicator_id", "BIGINT", "来源财务指标", null=True, fk="financial_indicator.indicator_id", on_delete="SET NULL"),
        f("report_year", "SMALLINT", "来源报告年度", null=True),
        f("source_label", "VARCHAR(255)", "来源标签"),
        f("source_excerpt", "TEXT", "来源原文或数据摘要", null=True),
        f("locator", "JSON", "来源定位信息，如行列号或段落", null=True),
        created_at(),
    ], indexes=[("idx_chat_source_message", ["message_id"])],
       checks=[("chk_chat_source_type", "source_type IN ('REPORT_ITEM','INDICATOR','REPORT_TEXT')"),
               ("chk_chat_source_year", "report_year IS NULL OR report_year BETWEEN 1900 AND 2100"),
               ("chk_chat_source_present", "report_id IS NOT NULL OR report_item_id IS NOT NULL OR indicator_id IS NOT NULL")]),

    table("消息与通知", "sys_announcement", "系统公告表", "保存管理员发布的系统公告及发布状态。", [
        pk("announcement_id", "公告主键"),
        f("publisher_id", "BIGINT", "发布人", fk="sys_user.user_id", on_delete="RESTRICT"),
        f("title", "VARCHAR(128)", "公告标题"),
        f("content", "TEXT", "公告正文"),
        f("status", "VARCHAR(16)", "状态：DRAFT/PUBLISHED/OFFLINE", default="'DRAFT'"),
        f("published_at", "DATETIME", "发布时间", null=True),
        created_at(), updated_at(),
    ], indexes=[("idx_announcement_status_time", ["status", "published_at"])],
       checks=[("chk_announcement_status", "status IN ('DRAFT','PUBLISHED','OFFLINE')")]),

    table("消息与通知", "notification", "用户消息通知表", "保存指标预警、数据就绪和系统公告的站内消息及已读状态。", [
        pk("notification_id", "通知主键"),
        f("user_id", "BIGINT", "接收用户", fk="sys_user.user_id", on_delete="CASCADE"),
        f("alert_id", "BIGINT", "关联指标预警", null=True, fk="indicator_alert.alert_id", on_delete="SET NULL"),
        f("announcement_id", "BIGINT", "关联系统公告", null=True, fk="sys_announcement.announcement_id", on_delete="SET NULL"),
        f("notification_type", "VARCHAR(16)", "类型：ALERT/IMPORT/ANNOUNCEMENT/SYSTEM"),
        f("title", "VARCHAR(128)", "消息标题"),
        f("content", "VARCHAR(1000)", "消息摘要"),
        f("related_url", "VARCHAR(500)", "站内跳转地址", null=True),
        f("is_read", "TINYINT", "是否已读：0否，1是", default="0", index=True),
        f("read_at", "DATETIME", "阅读时间", null=True),
        created_at(),
    ], indexes=[("idx_notification_user_unread", ["user_id", "is_read", "created_at"]), ("idx_notification_type", ["notification_type"])],
       checks=[("chk_notification_type", "notification_type IN ('ALERT','IMPORT','ANNOUNCEMENT','SYSTEM')"),
               ("chk_notification_read", "is_read IN (0,1)")]),
]


# Seed line items: code | exact source name | parent code | level | section | unit | section flag | total flag
BS_ITEMS_TEXT = r"""
BS_001|流动资产：||1|资产|元|1|0
BS_002|货币资金|BS_001|2|资产|元|0|0
BS_003|结算备付金|BS_001|2|资产|元|0|0
BS_004|拆出资金|BS_001|2|资产|元|0|0
BS_005|交易性金融资产|BS_001|2|资产|元|0|0
BS_006|以公允价值计量且其变动计入当期损益的金融资产|BS_001|2|资产|元|0|0
BS_007|衍生金融资产|BS_001|2|资产|元|0|0
BS_008|应收票据|BS_001|2|资产|元|0|0
BS_009|应收账款|BS_001|2|资产|元|0|0
BS_010|预付款项|BS_001|2|资产|元|0|0
BS_011|应收保费|BS_001|2|资产|元|0|0
BS_012|应收分保账款|BS_001|2|资产|元|0|0
BS_013|应收分保合同准备金|BS_001|2|资产|元|0|0
BS_014|应收利息|BS_001|2|资产|元|0|0
BS_015|应收股利|BS_001|2|资产|元|0|0
BS_016|其他应收款|BS_001|2|资产|元|0|0
BS_017|应收出口退税|BS_001|2|资产|元|0|0
BS_018|应收补贴款|BS_001|2|资产|元|0|0
BS_019|应收保证金|BS_001|2|资产|元|0|0
BS_020|内部应收款|BS_001|2|资产|元|0|0
BS_021|买入返售金融资产|BS_001|2|资产|元|0|0
BS_022|存货|BS_001|2|资产|元|0|0
BS_023|待摊费用|BS_001|2|资产|元|0|0
BS_024|一年内到期的非流动资产|BS_001|2|资产|元|0|0
BS_025|其他流动资产|BS_001|2|资产|元|0|0
BS_026|流动资产合计|BS_001|2|资产|元|0|1
BS_027|非流动资产：||1|资产|元|1|0
BS_028|发放贷款及垫款|BS_027|2|资产|元|0|0
BS_029|可供出售金融资产|BS_027|2|资产|元|0|0
BS_030|持有至到期投资|BS_027|2|资产|元|0|0
BS_031|长期应收款|BS_027|2|资产|元|0|0
BS_032|长期股权投资|BS_027|2|资产|元|0|0
BS_033|其他长期投资|BS_027|2|资产|元|0|0
BS_034|投资性房地产|BS_027|2|资产|元|0|0
BS_035|固定资产原值|BS_027|2|资产|元|0|0
BS_036|累计折旧|BS_027|2|资产|元|0|0
BS_037|固定资产净值|BS_027|2|资产|元|0|0
BS_038|固定资产减值准备|BS_027|2|资产|元|0|0
BS_039|固定资产|BS_027|2|资产|元|0|0
BS_040|在建工程|BS_027|2|资产|元|0|0
BS_041|工程物资|BS_027|2|资产|元|0|0
BS_042|固定资产清理|BS_027|2|资产|元|0|0
BS_043|生产性生物资产|BS_027|2|资产|元|0|0
BS_044|公益性生物资产|BS_027|2|资产|元|0|0
BS_045|油气资产|BS_027|2|资产|元|0|0
BS_046|无形资产|BS_027|2|资产|元|0|0
BS_047|开发支出|BS_027|2|资产|元|0|0
BS_048|商誉|BS_027|2|资产|元|0|0
BS_049|长期待摊费用|BS_027|2|资产|元|0|0
BS_050|股权分置流通权|BS_027|2|资产|元|0|0
BS_051|递延所得税资产|BS_027|2|资产|元|0|0
BS_052|其他非流动资产|BS_027|2|资产|元|0|0
BS_053|非流动资产合计|BS_027|2|资产|元|0|1
BS_054|资产总计||1|资产|元|0|1
BS_055|流动负债：||1|负债|元|1|0
BS_056|短期借款|BS_055|2|负债|元|0|0
BS_057|向中央银行借款|BS_055|2|负债|元|0|0
BS_058|吸收存款及同业存放|BS_055|2|负债|元|0|0
BS_059|拆入资金|BS_055|2|负债|元|0|0
BS_060|交易性金融负债|BS_055|2|负债|元|0|0
BS_061|以公允价值计量且其变动计入当期损益的金融负债|BS_055|2|负债|元|0|0
BS_062|衍生金融负债|BS_055|2|负债|元|0|0
BS_063|应付票据|BS_055|2|负债|元|0|0
BS_064|应付账款|BS_055|2|负债|元|0|0
BS_065|预收账款|BS_055|2|负债|元|0|0
BS_066|卖出回购金融资产款|BS_055|2|负债|元|0|0
BS_067|应付手续费及佣金|BS_055|2|负债|元|0|0
BS_068|应付职工薪酬|BS_055|2|负债|元|0|0
BS_069|应交税费|BS_055|2|负债|元|0|0
BS_070|应付利息|BS_055|2|负债|元|0|0
BS_071|应付股利|BS_055|2|负债|元|0|0
BS_072|其他应交款|BS_055|2|负债|元|0|0
BS_073|应付保证金|BS_055|2|负债|元|0|0
BS_074|内部应付款|BS_055|2|负债|元|0|0
BS_075|其他应付款|BS_055|2|负债|元|0|0
BS_076|预提费用|BS_055|2|负债|元|0|0
BS_077|预计流动负债|BS_055|2|负债|元|0|0
BS_078|应付分保账款|BS_055|2|负债|元|0|0
BS_079|保险合同准备金|BS_055|2|负债|元|0|0
BS_080|代理买卖证券款|BS_055|2|负债|元|0|0
BS_081|代理承销证券款|BS_055|2|负债|元|0|0
BS_082|国际票证结算|BS_055|2|负债|元|0|0
BS_083|国内票证结算|BS_055|2|负债|元|0|0
BS_084|递延收益|BS_055|2|负债|元|0|0
BS_085|应付短期债券|BS_055|2|负债|元|0|0
BS_086|一年内到期的非流动负债|BS_055|2|负债|元|0|0
BS_087|其他流动负债|BS_055|2|负债|元|0|0
BS_088|流动负债合计|BS_055|2|负债|元|0|1
BS_089|非流动负债：||1|负债|元|1|0
BS_090|长期借款|BS_089|2|负债|元|0|0
BS_091|应付债券|BS_089|2|负债|元|0|0
BS_092|长期应付款|BS_089|2|负债|元|0|0
BS_093|长期应付职工薪酬|BS_089|2|负债|元|0|0
BS_094|专项应付款|BS_089|2|负债|元|0|0
BS_095|预计非流动负债|BS_089|2|负债|元|0|0
BS_096|递延所得税负债|BS_089|2|负债|元|0|0
BS_097|长期递延收益|BS_089|2|负债|元|0|0
BS_098|其他非流动负债|BS_089|2|负债|元|0|0
BS_099|非流动负债合计|BS_089|2|负债|元|0|1
BS_100|负债合计||1|负债|元|0|1
BS_101|所有者权益（或股东权益）：||1|所有者权益|元|1|0
BS_102|实收资本（或股本）|BS_101|2|所有者权益|元|0|0
BS_103|资本公积|BS_101|2|所有者权益|元|0|0
BS_104|减：库存股|BS_101|2|所有者权益|元|0|0
BS_105|盈余公积|BS_101|2|所有者权益|元|0|0
BS_106|一般风险准备|BS_101|2|所有者权益|元|0|0
BS_107|未确定的投资损失|BS_101|2|所有者权益|元|0|0
BS_108|未分配利润|BS_101|2|所有者权益|元|0|0
BS_109|拟分配现金股利|BS_101|2|所有者权益|元|0|0
BS_110|外币报表折算差额|BS_101|2|所有者权益|元|0|0
BS_111|归属于母公司股东权益合计|BS_101|2|所有者权益|元|0|1
BS_112|少数股东权益|BS_101|2|所有者权益|元|0|0
BS_113|所有者权益（或股东权益）合计|BS_101|2|所有者权益|元|0|1
BS_114|负债和所有者权益（或股东权益）总计||1|负债和所有者权益|元|0|1
"""

IS_ITEMS_TEXT = r"""
IS_001|一、营业总收入||1|利润表|元|0|1
IS_002|营业收入|IS_001|2|利润表|元|0|0
IS_003|利息收入|IS_001|2|利润表|元|0|0
IS_004|已赚保费|IS_001|2|利润表|元|0|0
IS_005|手续费及佣金收入|IS_001|2|利润表|元|0|0
IS_006|房地产销售收入|IS_001|2|利润表|元|0|0
IS_007|其他业务收入|IS_001|2|利润表|元|0|0
IS_008|二、营业总成本||1|利润表|元|0|1
IS_009|营业成本|IS_008|2|利润表|元|0|0
IS_010|利息支出|IS_008|2|利润表|元|0|0
IS_011|手续费及佣金支出|IS_008|2|利润表|元|0|0
IS_012|房地产销售成本|IS_008|2|利润表|元|0|0
IS_013|研发费用|IS_008|2|利润表|元|0|0
IS_014|退保金|IS_008|2|利润表|元|0|0
IS_015|赔付支出净额|IS_008|2|利润表|元|0|0
IS_016|提取保险合同准备金净额|IS_008|2|利润表|元|0|0
IS_017|保单红利支出|IS_008|2|利润表|元|0|0
IS_018|分保费用|IS_008|2|利润表|元|0|0
IS_019|其他业务成本|IS_008|2|利润表|元|0|0
IS_020|营业税金及附加|IS_008|2|利润表|元|0|0
IS_021|销售费用|IS_008|2|利润表|元|0|0
IS_022|管理费用|IS_008|2|利润表|元|0|0
IS_023|财务费用|IS_008|2|利润表|元|0|0
IS_024|资产减值损失|IS_008|2|利润表|元|0|0
IS_025|公允价值变动收益||1|利润表|元|0|0
IS_026|投资收益||1|利润表|元|0|0
IS_027|其中:对联营企业和合营企业的投资收益|IS_026|2|利润表|元|0|0
IS_028|汇兑收益||1|利润表|元|0|0
IS_029|期货损益||1|利润表|元|0|0
IS_030|托管收益||1|利润表|元|0|0
IS_031|补贴收入||1|利润表|元|0|0
IS_032|其他业务利润||1|利润表|元|0|0
IS_033|三、营业利润||1|利润表|元|0|1
IS_034|营业外收入||1|利润表|元|0|0
IS_035|营业外支出||1|利润表|元|0|0
IS_036|非流动资产处置损失|IS_035|2|利润表|元|0|0
IS_037|四、利润总额||1|利润表|元|0|1
IS_038|所得税费用||1|利润表|元|0|0
IS_039|未确认投资损失||1|利润表|元|0|0
IS_040|五、净利润||1|利润表|元|0|1
IS_041|归属于母公司所有者的净利润|IS_040|2|利润表|元|0|0
IS_042|少数股东损益|IS_040|2|利润表|元|0|0
IS_043|六、每股收益||1|利润表|元|1|0
IS_044|(一) 基本每股收益|IS_043|2|利润表|元/股|0|0
IS_045|(二) 稀释每股收益|IS_043|2|利润表|元/股|0|0
IS_046|七、其他综合收益||1|利润表|元|0|0
IS_047|八、综合收益总额||1|利润表|元|0|1
IS_048|归属于母公司所有者的综合收益总额|IS_047|2|利润表|元|0|0
IS_049|归属于少数股东的综合收益总额|IS_047|2|利润表|元|0|0
"""

CF_ITEMS_TEXT = r"""
CF_001|一、经营活动产生的现金流量：||1|经营活动|元|1|0
CF_002|销售商品、提供劳务收到的现金|CF_001|2|经营活动|元|0|0
CF_003|客户存款和同业存放款项净增加额|CF_001|2|经营活动|元|0|0
CF_004|向中央银行借款净增加额|CF_001|2|经营活动|元|0|0
CF_005|向其他金融机构拆入资金净增加额|CF_001|2|经营活动|元|0|0
CF_006|收到原保险合同保费取得的现金|CF_001|2|经营活动|元|0|0
CF_007|收到再保险业务现金净额|CF_001|2|经营活动|元|0|0
CF_008|保户储金及投资款净增加额|CF_001|2|经营活动|元|0|0
CF_009|处置交易性金融资产净增加额|CF_001|2|经营活动|元|0|0
CF_010|收取利息、手续费及佣金的现金|CF_001|2|经营活动|元|0|0
CF_011|拆入资金净增加额|CF_001|2|经营活动|元|0|0
CF_012|回购业务资金净增加额|CF_001|2|经营活动|元|0|0
CF_013|收到的税费返还|CF_001|2|经营活动|元|0|0
CF_014|收到的其他与经营活动有关的现金|CF_001|2|经营活动|元|0|0
CF_015|经营活动现金流入小计|CF_001|2|经营活动|元|0|1
CF_016|购买商品、接受劳务支付的现金|CF_001|2|经营活动|元|0|0
CF_017|客户贷款及垫款净增加额|CF_001|2|经营活动|元|0|0
CF_018|存放中央银行和同业款项净增加额|CF_001|2|经营活动|元|0|0
CF_019|支付原保险合同赔付款项的现金|CF_001|2|经营活动|元|0|0
CF_020|支付利息、手续费及佣金的现金|CF_001|2|经营活动|元|0|0
CF_021|支付保单红利的现金|CF_001|2|经营活动|元|0|0
CF_022|支付给职工以及为职工支付的现金|CF_001|2|经营活动|元|0|0
CF_023|支付的各项税费|CF_001|2|经营活动|元|0|0
CF_024|支付的其他与经营活动有关的现金|CF_001|2|经营活动|元|0|0
CF_025|经营活动现金流出小计|CF_001|2|经营活动|元|0|1
CF_026|经营活动产生的现金流量净额|CF_001|2|经营活动|元|0|1
CF_027|二、投资活动产生的现金流量：||1|投资活动|元|1|0
CF_028|收回投资所收到的现金|CF_027|2|投资活动|元|0|0
CF_029|取得投资收益所收到的现金|CF_027|2|投资活动|元|0|0
CF_030|处置固定资产、无形资产和其他长期资产所收回的现金净额|CF_027|2|投资活动|元|0|0
CF_031|处置子公司及其他营业单位收到的现金净额|CF_027|2|投资活动|元|0|0
CF_032|收到的其他与投资活动有关的现金|CF_027|2|投资活动|元|0|0
CF_033|投资活动现金流入小计|CF_027|2|投资活动|元|0|1
CF_034|购建固定资产、无形资产和其他长期资产所支付的现金|CF_027|2|投资活动|元|0|0
CF_035|投资所支付的现金|CF_027|2|投资活动|元|0|0
CF_036|质押贷款净增加额|CF_027|2|投资活动|元|0|0
CF_037|取得子公司及其他营业单位支付的现金净额|CF_027|2|投资活动|元|0|0
CF_038|支付的其他与投资活动有关的现金|CF_027|2|投资活动|元|0|0
CF_039|投资活动现金流出小计|CF_027|2|投资活动|元|0|1
CF_040|投资活动产生的现金流量净额|CF_027|2|投资活动|元|0|1
CF_041|三、筹资活动产生的现金流量：||1|筹资活动|元|1|0
CF_042|吸收投资收到的现金|CF_041|2|筹资活动|元|0|0
CF_043|其中：子公司吸收少数股东投资收到的现金|CF_042|3|筹资活动|元|0|0
CF_044|取得借款收到的现金|CF_041|2|筹资活动|元|0|0
CF_045|发行债券收到的现金|CF_041|2|筹资活动|元|0|0
CF_046|收到其他与筹资活动有关的现金|CF_041|2|筹资活动|元|0|0
CF_047|筹资活动现金流入小计|CF_041|2|筹资活动|元|0|1
CF_048|偿还债务支付的现金|CF_041|2|筹资活动|元|0|0
CF_049|分配股利、利润或偿付利息所支付的现金|CF_041|2|筹资活动|元|0|0
CF_050|其中：子公司支付给少数股东的股利、利润|CF_049|3|筹资活动|元|0|0
CF_051|支付其他与筹资活动有关的现金|CF_041|2|筹资活动|元|0|0
CF_052|筹资活动现金流出小计|CF_041|2|筹资活动|元|0|1
CF_053|筹资活动产生的现金流量净额|CF_041|2|筹资活动|元|0|1
CF_054|四、汇率变动对现金及现金等价物的影响||1|现金净变动|元|0|0
CF_055|五、现金及现金等价物净增加额||1|现金净变动|元|0|1
CF_056|加:期初现金及现金等价物余额|CF_055|2|现金净变动|元|0|0
CF_057|六、期末现金及现金等价物余额||1|现金净变动|元|0|1
CF_058|补充资料：||1|补充资料|元|1|0
CF_059|净利润|CF_058|2|补充资料|元|0|0
CF_060|少数股东权益|CF_058|2|补充资料|元|0|0
CF_061|未确认的投资损失|CF_058|2|补充资料|元|0|0
CF_062|资产减值准备|CF_058|2|补充资料|元|0|0
CF_063|固定资产折旧、油气资产折耗、生产性物资折旧|CF_058|2|补充资料|元|0|0
CF_064|无形资产摊销|CF_058|2|补充资料|元|0|0
CF_065|长期待摊费用摊销|CF_058|2|补充资料|元|0|0
CF_066|待摊费用的减少|CF_058|2|补充资料|元|0|0
CF_067|预提费用的增加|CF_058|2|补充资料|元|0|0
CF_068|处置固定资产、无形资产和其他长期资产的损失|CF_058|2|补充资料|元|0|0
CF_069|固定资产报废损失|CF_058|2|补充资料|元|0|0
CF_070|公允价值变动损失|CF_058|2|补充资料|元|0|0
CF_071|递延收益增加（减：减少）|CF_058|2|补充资料|元|0|0
CF_072|预计负债|CF_058|2|补充资料|元|0|0
CF_073|财务费用|CF_058|2|补充资料|元|0|0
CF_074|投资损失|CF_058|2|补充资料|元|0|0
CF_075|递延所得税资产减少|CF_058|2|补充资料|元|0|0
CF_076|递延所得税负债增加|CF_058|2|补充资料|元|0|0
CF_077|存货的减少|CF_058|2|补充资料|元|0|0
CF_078|经营性应收项目的减少|CF_058|2|补充资料|元|0|0
CF_079|经营性应付项目的增加|CF_058|2|补充资料|元|0|0
CF_080|已完工尚未结算款的减少(减:增加)|CF_058|2|补充资料|元|0|0
CF_081|已结算尚未完工款的增加(减:减少)|CF_058|2|补充资料|元|0|0
CF_082|其他|CF_058|2|补充资料|元|0|0
CF_083|经营活动产生现金流量净额|CF_058|2|补充资料|元|0|1
CF_084|债务转为资本|CF_058|2|补充资料|元|0|0
CF_085|一年内到期的可转换公司债券|CF_058|2|补充资料|元|0|0
CF_086|融资租入固定资产|CF_058|2|补充资料|元|0|0
CF_087|现金的期末余额|CF_058|2|补充资料|元|0|0
CF_088|现金的期初余额|CF_058|2|补充资料|元|0|0
CF_089|现金等价物的期末余额|CF_058|2|补充资料|元|0|0
CF_090|现金等价物的期初余额|CF_058|2|补充资料|元|0|0
CF_091|现金及现金等价物的净增加额|CF_058|2|补充资料|元|0|1
"""


def parse_items(text, statement_type):
    rows = []
    for order, line in enumerate(text.strip().splitlines(), start=1):
        code, name, parent, level, section, unit, is_section, is_total = line.split("|")
        rows.append({
            "statement_type": statement_type, "item_code": code, "item_name": name,
            "parent_code": parent or None, "item_level": int(level), "section_name": section,
            "source_row_no": order + 1, "display_order": order, "default_unit": unit,
            "value_semantics": "PER_SHARE" if unit == "元/股" else "AMOUNT",
            "is_section": int(is_section), "is_total": int(is_total), "status": 1,
        })
    return rows


STATEMENT_ITEMS = parse_items(BS_ITEMS_TEXT, "BS") + parse_items(IS_ITEMS_TEXT, "IS") + parse_items(CF_ITEMS_TEXT, "CF")

ROLES = [
    ("admin", "系统管理员", "全部管理权限、系统参数、用户权限和审计日志"),
    ("analyst", "财务分析师", "对话式分析、总体运行分析、看板和对比分析"),
    ("user", "普通用户", "授权范围内公司数据的只读分析与智能问答"),
    ("data", "数据管理员", "公司档案维护与财务报告导入"),
]

SYSTEM_PARAMS = [
    ("import.max_rows", "单次导入最大行数", "100000", "NUMBER", "0", "100000", "服务端硬性上限，超过即拒绝"),
    ("report.year.min", "导入界面最小年度", "2005", "NUMBER", "1900", "2100", "当前页面可选范围；物理模型兼容更早历史数据"),
    ("report.year.max", "导入界面最大年度", "2027", "NUMBER", "1900", "2100", "当前页面可选范围；按年度维护"),
    ("session.timeout_minutes", "会话超时分钟数", "30", "NUMBER", "1", "1440", "登录会话空闲超时时间"),
    ("score.weight.debt", "偿债能力评分权重", "0.25", "NUMBER", "0", "1", "综合评分固定权重"),
    ("score.weight.operation", "营运能力评分权重", "0.20", "NUMBER", "0", "1", "综合评分固定权重"),
    ("score.weight.growth", "成长能力评分权重", "0.15", "NUMBER", "0", "1", "综合评分固定权重"),
    ("score.weight.profitability", "盈利能力评分权重", "0.25", "NUMBER", "0", "1", "综合评分固定权重"),
    ("score.weight.cashflow", "现金流评分权重", "0.15", "NUMBER", "0", "1", "综合评分固定权重"),
    ("alert.debt_ratio.max", "资产负债率预警上限", "70", "NUMBER", "0", "100", "单位%，超过阈值生成关注预警"),
    ("alert.ar_turnover_yoy.min", "应收周转同比降幅阈值", "-20", "NUMBER", "-100", "0", "单位%，低于阈值生成关注预警"),
    ("alert.net_cash_ratio.min", "净现比预警下限", "1", "NUMBER", "0", None, "经营活动现金流量净额/净利润，低于阈值提示"),
]

INDICATOR_FORMULAS = [
    ("GROSS_MARGIN", "毛利率", "(营业收入-营业成本)/NULLIF(营业收入,0)*100", "%"),
    ("NET_MARGIN", "净利率", "净利润/NULLIF(营业收入,0)*100", "%"),
    ("OPERATING_MARGIN", "营业利润率", "营业利润/NULLIF(营业收入,0)*100", "%"),
    ("ROA", "总资产收益率", "净利润/NULLIF(平均总资产,0)*100", "%"),
    ("ROE", "净资产收益率", "归属于母公司所有者的净利润/NULLIF(平均归属于母公司股东权益,0)*100", "%"),
    ("DEBT_RATIO", "资产负债率", "负债合计/NULLIF(资产总计,0)*100", "%"),
    ("CURRENT_RATIO", "流动比率", "流动资产合计/NULLIF(流动负债合计,0)", "倍"),
    ("QUICK_RATIO", "速动比率", "(流动资产合计-存货)/NULLIF(流动负债合计,0)", "倍"),
    ("TOTAL_ASSET_TURNOVER", "总资产周转率", "营业收入/NULLIF(平均总资产,0)", "次"),
    ("INVENTORY_TURNOVER", "存货周转率", "营业成本/NULLIF(平均存货,0)", "次"),
    ("AR_TURNOVER", "应收账款周转率", "营业收入/NULLIF(平均应收账款,0)", "次"),
    ("REVENUE_GROWTH", "营收增长率", "(本期营业收入-上期营业收入)/NULLIF(ABS(上期营业收入),0)*100", "%"),
    ("NET_PROFIT_GROWTH", "净利润增长率", "(本期净利润-上期净利润)/NULLIF(ABS(上期净利润),0)*100", "%"),
    ("TOTAL_ASSET_GROWTH", "总资产增长率", "(期末资产总计-期初资产总计)/NULLIF(ABS(期初资产总计),0)*100", "%"),
    ("NET_CASH_RATIO", "净现比", "经营活动产生的现金流量净额/NULLIF(净利润,0)", "倍"),
]
