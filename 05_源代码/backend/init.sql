-- ============================================================================
-- 基于AI智能体的上市公司财务分析系统 · MySQL 8 初始化脚本
-- 设计日期：2026-11-25
-- 依据：需求定义书、PRD V1.3、模板.xls、ticketServer.sql及三大财务报表
-- 警告：本脚本会删除当前数据库中的同名表。执行前请备份并确认目标数据库。
-- 字符集：utf8mb4；存储引擎：InnoDB；金额空白保持NULL，不以0代替。
-- ============================================================================

SET NAMES utf8mb4;
SET time_zone = '+08:00';
CREATE DATABASE IF NOT EXISTS `financial_analysis` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `financial_analysis`;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `notification`;
DROP TABLE IF EXISTS `sys_announcement`;
DROP TABLE IF EXISTS `chat_source`;
DROP TABLE IF EXISTS `chat_session_report`;
DROP TABLE IF EXISTS `chat_message`;
DROP TABLE IF EXISTS `chat_session`;
DROP TABLE IF EXISTS `comparison_view_company`;
DROP TABLE IF EXISTS `comparison_view`;
DROP TABLE IF EXISTS `analysis_report`;
DROP TABLE IF EXISTS `analysis_result`;
DROP TABLE IF EXISTS `analysis_task`;
DROP TABLE IF EXISTS `analysis_plan_indicator`;
DROP TABLE IF EXISTS `analysis_plan`;
DROP TABLE IF EXISTS `indicator_alert`;
DROP TABLE IF EXISTS `financial_indicator`;
DROP TABLE IF EXISTS `report_item`;
DROP TABLE IF EXISTS `statement_item_def`;
DROP TABLE IF EXISTS `report_validation`;
DROP TABLE IF EXISTS `import_error`;
DROP TABLE IF EXISTS `financial_report`;
DROP TABLE IF EXISTS `import_batch`;
DROP TABLE IF EXISTS `sys_log`;
DROP TABLE IF EXISTS `sys_param`;
DROP TABLE IF EXISTS `sys_dict`;
DROP TABLE IF EXISTS `user_company_follow`;
DROP TABLE IF EXISTS `company_year_scope`;
DROP TABLE IF EXISTS `sys_user_preference`;
DROP TABLE IF EXISTS `company_info`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `sys_role`;
DROP VIEW IF EXISTS `v_financial_indicator_trend`;
DROP VIEW IF EXISTS `v_company_data_completeness`;
DROP VIEW IF EXISTS `v_report_item_detail`;
SET FOREIGN_KEY_CHECKS = 1;

-- 系统与权限：定义管理员、财务分析师、普通用户和数据管理员的角色边界。
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `role_code` VARCHAR(16) NOT NULL COMMENT '角色编码',
  `role_name` VARCHAR(32) NOT NULL COMMENT '角色名称',
  `description` VARCHAR(255) NULL DEFAULT NULL COMMENT '角色权限说明',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`role_code`),
  UNIQUE KEY `uk_sys_role_name` (`role_name`),
  CONSTRAINT `chk_sys_role_status` CHECK (status IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';

-- 系统与权限：保存登录账号、个人资料、角色与安全状态；密码仅保存加盐哈希。
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `user_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号',
  `password_hash` VARCHAR(255) NOT NULL COMMENT '密码哈希（BCrypt等加盐哈希）',
  `real_name` VARCHAR(64) NULL DEFAULT NULL COMMENT '用户姓名',
  `role_code` VARCHAR(16) NOT NULL COMMENT '角色编码',
  `department` VARCHAR(64) NULL DEFAULT NULL COMMENT '所属部门',
  `email` VARCHAR(128) NULL DEFAULT NULL COMMENT '电子邮箱',
  `phone` VARCHAR(32) NULL DEFAULT NULL COMMENT '手机号码',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1正常，0停用',
  `fail_count` SMALLINT NOT NULL DEFAULT 0 COMMENT '连续登录失败次数，仅记录不锁定',
  `last_login_at` DATETIME NULL DEFAULT NULL COMMENT '最近登录时间',
  `password_changed_at` DATETIME NULL DEFAULT NULL COMMENT '密码最近修改时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_sys_user_username` (`username`),
  UNIQUE KEY `uk_sys_user_email` (`email`),
  UNIQUE KEY `uk_sys_user_phone` (`phone`),
  KEY `idx_sys_user_role_code` (`role_code`),
  KEY `idx_sys_user_status` (`status`),
  CONSTRAINT `fk_sys_user_role_code_sys_role` FOREIGN KEY (`role_code`) REFERENCES `sys_role` (`role_code`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_sys_user_status` CHECK (status IN (0,1)),
  CONSTRAINT `chk_sys_user_fail_count` CHECK (fail_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 公司档案：维护可被分析的上市公司档案及固定行业口径；有报告的公司只允许停用。
DROP TABLE IF EXISTS `company_info`;
CREATE TABLE `company_info` (
  `company_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '公司主键',
  `stock_code` VARCHAR(16) NOT NULL COMMENT '证券代码',
  `company_name` VARCHAR(128) NOT NULL COMMENT '公司名称',
  `industry_code` VARCHAR(32) NOT NULL COMMENT '所属行业编码',
  `industry_name` VARCHAR(64) NOT NULL COMMENT '所属行业名称',
  `listing_board` VARCHAR(32) NULL DEFAULT NULL COMMENT '上市板块',
  `listing_date` DATE NULL DEFAULT NULL COMMENT '上市日期',
  `registered_address` VARCHAR(255) NULL DEFAULT NULL COMMENT '注册地址',
  `main_business` VARCHAR(500) NULL DEFAULT NULL COMMENT '主营业务，上限500字',
  `report_cycle` VARCHAR(16) NOT NULL DEFAULT '年报' COMMENT '报告披露周期',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1正常，0停用',
  `remark` VARCHAR(500) NULL DEFAULT NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`company_id`),
  UNIQUE KEY `uk_company_stock_code` (`stock_code`),
  KEY `idx_company_industry` (`industry_code`),
  KEY `idx_company_info_status` (`status`),
  CONSTRAINT `chk_company_status` CHECK (status IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='上市公司信息表';

-- 系统与权限：保存个人中心与分析、通知相关的用户偏好，每个用户一条记录。
DROP TABLE IF EXISTS `sys_user_preference`;
CREATE TABLE `sys_user_preference` (
  `user_id` BIGINT NOT NULL COMMENT '用户主键',
  `default_company_id` BIGINT NULL DEFAULT NULL COMMENT '默认公司',
  `default_start_year` SMALLINT NULL DEFAULT NULL COMMENT '默认起始年度',
  `default_end_year` SMALLINT NULL DEFAULT NULL COMMENT '默认结束年度',
  `analysis_display_mode` VARCHAR(32) NULL DEFAULT NULL COMMENT '自定义分析展示方式',
  `notify_inapp` TINYINT NOT NULL DEFAULT 1 COMMENT '站内消息开关，站内消息必达',
  `notify_email` TINYINT NOT NULL DEFAULT 0 COMMENT '邮件提醒开关',
  `notify_sms` TINYINT NOT NULL DEFAULT 0 COMMENT '短信提醒开关',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  KEY `idx_sys_user_preference_default_company_id` (`default_company_id`),
  CONSTRAINT `fk_sys_user_preference_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_sys_user_preference_default_company_id_company_info` FOREIGN KEY (`default_company_id`) REFERENCES `company_info` (`company_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_user_pref_years` CHECK ((default_start_year IS NULL OR default_start_year BETWEEN 1900 AND 2100) AND (default_end_year IS NULL OR default_end_year BETWEEN 1900 AND 2100) AND (default_start_year IS NULL OR default_end_year IS NULL OR default_start_year <= default_end_year)),
  CONSTRAINT `chk_user_pref_channels` CHECK (notify_inapp = 1 AND notify_email IN (0,1) AND notify_sms IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户偏好表';

-- 公司档案：维护公司各年度应覆盖的三大报表范围，是数据完整度计算的分母来源。
DROP TABLE IF EXISTS `company_year_scope`;
CREATE TABLE `company_year_scope` (
  `scope_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '覆盖范围主键',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `report_year` SMALLINT NOT NULL COMMENT '覆盖年度',
  `require_bs` TINYINT NOT NULL DEFAULT 1 COMMENT '是否需要资产负债表',
  `require_is` TINYINT NOT NULL DEFAULT 1 COMMENT '是否需要利润表',
  `require_cf` TINYINT NOT NULL DEFAULT 1 COMMENT '是否需要现金流量表',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`scope_id`),
  UNIQUE KEY `uk_company_scope_year` (`company_id`, `report_year`),
  CONSTRAINT `fk_company_year_scope_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_company_scope_year` CHECK (report_year BETWEEN 1900 AND 2100),
  CONSTRAINT `chk_company_scope_flags` CHECK (require_bs IN (0,1) AND require_is IN (0,1) AND require_cf IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公司数据覆盖范围表';

-- 公司档案：保存工作台关注公司列表，实现用户与公司多对多关系。
DROP TABLE IF EXISTS `user_company_follow`;
CREATE TABLE `user_company_follow` (
  `follow_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '关注主键',
  `user_id` BIGINT NOT NULL COMMENT '用户主键',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `sort_no` INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`follow_id`),
  UNIQUE KEY `uk_user_company_follow` (`user_id`, `company_id`),
  KEY `idx_user_company_follow_company_id` (`company_id`),
  CONSTRAINT `fk_user_company_follow_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_user_company_follow_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户关注公司表';

-- 系统与权限：保存指标分类等可维护枚举；本期行业固定20项由应用枚举，不强制落入字典。
DROP TABLE IF EXISTS `sys_dict`;
CREATE TABLE `sys_dict` (
  `dict_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '字典主键',
  `dict_type` VARCHAR(32) NOT NULL COMMENT '字典类型编码',
  `item_code` VARCHAR(64) NOT NULL COMMENT '字典项编码',
  `item_name` VARCHAR(128) NOT NULL COMMENT '字典项名称',
  `sort_no` INT NOT NULL DEFAULT 0 COMMENT '排序号',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
  `remark` VARCHAR(255) NULL DEFAULT NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`dict_id`),
  UNIQUE KEY `uk_sys_dict_type_item` (`dict_type`, `item_code`),
  KEY `idx_sys_dict_type_status` (`dict_type`, `status`),
  CONSTRAINT `chk_sys_dict_status` CHECK (status IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统数据字典表';

-- 系统与权限：统一保存评分权重、预警阈值、导入限制和会话参数，并记录修改原因。
DROP TABLE IF EXISTS `sys_param`;
CREATE TABLE `sys_param` (
  `param_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '参数主键',
  `param_key` VARCHAR(64) NOT NULL COMMENT '参数编码',
  `param_name` VARCHAR(128) NOT NULL COMMENT '参数名称',
  `param_value` TEXT NOT NULL COMMENT '参数值',
  `param_type` VARCHAR(16) NOT NULL DEFAULT 'STRING' COMMENT '参数类型：STRING/NUMBER/BOOLEAN/JSON',
  `value_min` DECIMAL(18,4) NULL DEFAULT NULL COMMENT '允许最小值',
  `value_max` DECIMAL(18,4) NULL DEFAULT NULL COMMENT '允许最大值',
  `description` VARCHAR(500) NULL DEFAULT NULL COMMENT '参数含义与取值说明',
  `update_reason` VARCHAR(500) NULL DEFAULT NULL COMMENT '最近修改原因',
  `updated_by` BIGINT NULL DEFAULT NULL COMMENT '最近修改人',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`param_id`),
  UNIQUE KEY `uk_sys_param_key` (`param_key`),
  KEY `idx_sys_param_updated_by` (`updated_by`),
  CONSTRAINT `fk_sys_param_updated_by_sys_user` FOREIGN KEY (`updated_by`) REFERENCES `sys_user` (`user_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_sys_param_type` CHECK (param_type IN ('STRING','NUMBER','BOOLEAN','JSON'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统参数表';

-- 系统与权限：记录登录、导入、参数修改和分析任务等关键操作；日志只增不删。
DROP TABLE IF EXISTS `sys_log`;
CREATE TABLE `sys_log` (
  `log_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志主键',
  `user_id` BIGINT NULL DEFAULT NULL COMMENT '操作用户',
  `module_code` VARCHAR(32) NOT NULL COMMENT '功能模块编码',
  `operation` VARCHAR(128) NOT NULL COMMENT '操作名称',
  `request_method` VARCHAR(8) NULL DEFAULT NULL COMMENT '请求方法',
  `request_uri` VARCHAR(255) NULL DEFAULT NULL COMMENT '请求地址',
  `request_params` TEXT NULL DEFAULT NULL COMMENT '请求参数摘要，敏感字段须脱敏',
  `biz_type` VARCHAR(32) NULL DEFAULT NULL COMMENT '关联业务类型',
  `biz_id` VARCHAR(64) NULL DEFAULT NULL COMMENT '关联业务主键',
  `old_value` TEXT NULL DEFAULT NULL COMMENT '变更前值',
  `new_value` TEXT NULL DEFAULT NULL COMMENT '变更后值',
  `ip_address` VARCHAR(64) NULL DEFAULT NULL COMMENT '来源IP',
  `user_agent` VARCHAR(500) NULL DEFAULT NULL COMMENT '客户端信息',
  `result_status` VARCHAR(16) NOT NULL DEFAULT 'SUCCESS' COMMENT '结果：SUCCESS/FAILED',
  `error_message` TEXT NULL DEFAULT NULL COMMENT '失败原因',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`log_id`),
  KEY `idx_sys_log_user_time` (`user_id`, `created_at`),
  KEY `idx_sys_log_biz` (`biz_type`, `biz_id`),
  KEY `idx_sys_log_result_status` (`result_status`),
  CONSTRAINT `fk_sys_log_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_sys_log_result` CHECK (result_status IN ('SUCCESS','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统操作日志表';

-- 报告与导入：记录一次导入的进度、成功失败统计及错误报告位置。
DROP TABLE IF EXISTS `import_batch`;
CREATE TABLE `import_batch` (
  `batch_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '导入批次主键',
  `batch_no` VARCHAR(40) NOT NULL COMMENT '导入批次编号',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `report_year` SMALLINT NOT NULL COMMENT '导入年度',
  `operator_id` BIGINT NOT NULL COMMENT '操作人',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/PARSING/PARTIAL_SUCCESS/SUCCESS/FAILED',
  `total_rows` INT NOT NULL DEFAULT 0 COMMENT '总行数',
  `success_rows` INT NOT NULL DEFAULT 0 COMMENT '成功行数',
  `failed_rows` INT NOT NULL DEFAULT 0 COMMENT '失败行数',
  `error_report_path` VARCHAR(500) NULL DEFAULT NULL COMMENT '错误报告文件路径',
  `started_at` DATETIME NULL DEFAULT NULL COMMENT '开始时间',
  `completed_at` DATETIME NULL DEFAULT NULL COMMENT '完成时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`batch_id`),
  UNIQUE KEY `uk_import_batch_no` (`batch_no`),
  KEY `idx_import_batch_company_year` (`company_id`, `report_year`, `created_at`),
  KEY `idx_import_batch_operator_id` (`operator_id`),
  KEY `idx_import_batch_status` (`status`),
  CONSTRAINT `fk_import_batch_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_import_batch_operator_id_sys_user` FOREIGN KEY (`operator_id`) REFERENCES `sys_user` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_import_batch_year` CHECK (report_year BETWEEN 1900 AND 2100),
  CONSTRAINT `chk_import_batch_status` CHECK (status IN ('PENDING','PARSING','PARTIAL_SUCCESS','SUCCESS','FAILED')),
  CONSTRAINT `chk_import_batch_rows` CHECK (total_rows >= 0 AND success_rows >= 0 AND failed_rows >= 0 AND success_rows + failed_rows <= total_rows)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='财务报告导入批次表';

-- 报告与导入：统一保存三大报表的报告日期、期间、口径、来源文件与归档状态；长表模型的报告头。
DROP TABLE IF EXISTS `financial_report`;
CREATE TABLE `financial_report` (
  `report_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '报告主键',
  `batch_id` BIGINT NULL DEFAULT NULL COMMENT '导入批次',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `report_date` DATE NOT NULL COMMENT '报告截止日期',
  `report_year` SMALLINT NOT NULL COMMENT '报告年度',
  `report_type` VARCHAR(16) NOT NULL COMMENT '期间类型：Q1/H1/Q3/ANNUAL',
  `statement_type` VARCHAR(8) NOT NULL COMMENT '报表类型：BS资产负债表/IS利润表/CF现金流量表',
  `report_scope` VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN' COMMENT '报表口径：UNKNOWN/CONSOLIDATED/PARENT',
  `value_basis` VARCHAR(16) NOT NULL COMMENT '数值口径：POINT时点/CUMULATIVE累计',
  `data_status` TINYINT NOT NULL DEFAULT 0 COMMENT '数据状态：0草稿，1已归档',
  `unit` VARCHAR(16) NOT NULL DEFAULT '元' COMMENT '默认金额单位',
  `source_file_name` VARCHAR(255) NULL DEFAULT NULL COMMENT '来源文件名',
  `source_file_path` VARCHAR(500) NULL DEFAULT NULL COMMENT '来源文件路径',
  `source_file_hash` CHAR(64) NULL DEFAULT NULL COMMENT '来源文件SHA-256',
  `version_no` INT NOT NULL DEFAULT 1 COMMENT '数据版本号',
  `imported_by` BIGINT NULL DEFAULT NULL COMMENT '导入人',
  `archived_at` DATETIME NULL DEFAULT NULL COMMENT '归档时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`report_id`),
  UNIQUE KEY `uk_financial_report_official` (`company_id`, `statement_type`, `report_date`, `report_scope`),
  KEY `idx_report_company_year` (`company_id`, `report_year`, `statement_type`),
  KEY `idx_report_batch` (`batch_id`),
  KEY `idx_financial_report_data_status` (`data_status`),
  KEY `idx_financial_report_imported_by` (`imported_by`),
  CONSTRAINT `fk_financial_report_batch_id_import_batch` FOREIGN KEY (`batch_id`) REFERENCES `import_batch` (`batch_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_financial_report_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_financial_report_imported_by_sys_user` FOREIGN KEY (`imported_by`) REFERENCES `sys_user` (`user_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_financial_report_year` CHECK (report_year BETWEEN 1900 AND 2100),
  CONSTRAINT `chk_financial_report_type` CHECK (report_type IN ('Q1','H1','Q3','ANNUAL')),
  CONSTRAINT `chk_financial_report_statement` CHECK (statement_type IN ('BS','IS','CF')),
  CONSTRAINT `chk_financial_report_scope` CHECK (report_scope IN ('UNKNOWN','CONSOLIDATED','PARENT')),
  CONSTRAINT `chk_financial_report_basis` CHECK ((statement_type = 'BS' AND value_basis = 'POINT') OR (statement_type IN ('IS','CF') AND value_basis = 'CUMULATIVE')),
  CONSTRAINT `chk_financial_report_status` CHECK (data_status IN (0,1)),
  CONSTRAINT `chk_financial_report_version` CHECK (version_no >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='财务报告主表';

-- 报告与导入：逐行保存导入失败位置、原始数据和失败原因，支持部分成功与错误报告下载。
DROP TABLE IF EXISTS `import_error`;
CREATE TABLE `import_error` (
  `error_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '错误主键',
  `batch_id` BIGINT NOT NULL COMMENT '导入批次',
  `report_id` BIGINT NULL DEFAULT NULL COMMENT '关联报告',
  `source_row_no` INT NOT NULL COMMENT '源文件行号，标题行可为0',
  `source_column_no` SMALLINT NULL DEFAULT NULL COMMENT '源数据列号，B列为2',
  `field_name` VARCHAR(128) NULL DEFAULT NULL COMMENT '出错字段或科目',
  `error_code` VARCHAR(32) NULL DEFAULT NULL COMMENT '错误编码',
  `error_message` VARCHAR(1000) NOT NULL COMMENT '失败原因',
  `raw_data` JSON NULL DEFAULT NULL COMMENT '原始行数据JSON',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`error_id`),
  KEY `idx_import_error_batch_row` (`batch_id`, `source_row_no`),
  KEY `idx_import_error_report_id` (`report_id`),
  CONSTRAINT `fk_import_error_batch_id_import_batch` FOREIGN KEY (`batch_id`) REFERENCES `import_batch` (`batch_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_import_error_report_id_financial_report` FOREIGN KEY (`report_id`) REFERENCES `financial_report` (`report_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_import_error_row` CHECK (source_row_no >= 0),
  CONSTRAINT `chk_import_error_col` CHECK (source_column_no IS NULL OR source_column_no >= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='导入失败行明细表';

-- 报告与导入：保存强校验和预警校验结果；差异只记录和告警，不自动修改源数据。
DROP TABLE IF EXISTS `report_validation`;
CREATE TABLE `report_validation` (
  `validation_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '校验结果主键',
  `batch_id` BIGINT NULL DEFAULT NULL COMMENT '导入批次',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `report_date` DATE NOT NULL COMMENT '校验报告日期',
  `primary_report_id` BIGINT NULL DEFAULT NULL COMMENT '主报告',
  `related_report_id` BIGINT NULL DEFAULT NULL COMMENT '关联报告',
  `rule_code` VARCHAR(64) NOT NULL COMMENT '校验规则编码',
  `rule_name` VARCHAR(128) NOT NULL COMMENT '校验规则名称',
  `rule_level` VARCHAR(8) NOT NULL COMMENT '规则级别：ERROR强校验/WARNING预警',
  `validation_status` VARCHAR(16) NOT NULL COMMENT '结果：PASSED/FAILED/SKIPPED',
  `expected_amount` DECIMAL(20,4) NULL DEFAULT NULL COMMENT '期望金额',
  `actual_amount` DECIMAL(20,4) NULL DEFAULT NULL COMMENT '实际金额',
  `difference_amount` DECIMAL(20,4) NULL DEFAULT NULL COMMENT '差异金额',
  `message` VARCHAR(1000) NULL DEFAULT NULL COMMENT '校验说明',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`validation_id`),
  KEY `idx_validation_company_date` (`company_id`, `report_date`),
  KEY `idx_validation_rule_status` (`rule_code`, `validation_status`),
  KEY `idx_report_validation_batch_id` (`batch_id`),
  KEY `idx_report_validation_primary_report_id` (`primary_report_id`),
  KEY `idx_report_validation_related_report_id` (`related_report_id`),
  CONSTRAINT `fk_report_validation_batch_id_import_batch` FOREIGN KEY (`batch_id`) REFERENCES `import_batch` (`batch_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_report_validation_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_report_validation_primary_report_id_financial_report` FOREIGN KEY (`primary_report_id`) REFERENCES `financial_report` (`report_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_report_validation_related_report_id_financial_report` FOREIGN KEY (`related_report_id`) REFERENCES `financial_report` (`report_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_validation_level` CHECK (rule_level IN ('ERROR','WARNING')),
  CONSTRAINT `chk_validation_status` CHECK (validation_status IN ('PASSED','FAILED','SKIPPED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报表质量校验结果表';

-- 报告与导入：维护三大报表标准行项目、层级、来源顺序和默认单位；空标题行也可定义。
DROP TABLE IF EXISTS `statement_item_def`;
CREATE TABLE `statement_item_def` (
  `item_def_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '科目定义主键',
  `statement_type` VARCHAR(8) NOT NULL COMMENT '适用报表：BS/IS/CF',
  `item_code` VARCHAR(40) NOT NULL COMMENT '标准科目编码',
  `item_name` VARCHAR(128) NOT NULL COMMENT '标准科目名称',
  `parent_code` VARCHAR(40) NULL DEFAULT NULL COMMENT '父级标准科目编码',
  `item_level` TINYINT NOT NULL DEFAULT 1 COMMENT '科目层级',
  `section_name` VARCHAR(128) NULL DEFAULT NULL COMMENT '报表分部名称',
  `source_row_no` INT NULL DEFAULT NULL COMMENT '源模板行号',
  `display_order` SMALLINT NOT NULL COMMENT '展示顺序',
  `default_unit` VARCHAR(16) NOT NULL DEFAULT '元' COMMENT '默认单位',
  `value_semantics` VARCHAR(16) NOT NULL COMMENT '数值语义：AMOUNT金额/PER_SHARE每股',
  `is_section` TINYINT NOT NULL DEFAULT 0 COMMENT '是否空标题行',
  `is_total` TINYINT NOT NULL DEFAULT 0 COMMENT '是否合计或净额行',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`item_def_id`),
  UNIQUE KEY `uk_statement_item_code` (`statement_type`, `item_code`),
  KEY `idx_statement_item_order` (`statement_type`, `display_order`),
  CONSTRAINT `chk_statement_item_type` CHECK (statement_type IN ('BS','IS','CF')),
  CONSTRAINT `chk_statement_item_semantics` CHECK (value_semantics IN ('AMOUNT','PER_SHARE')),
  CONSTRAINT `chk_statement_item_flags` CHECK (is_section IN (0,1) AND is_total IN (0,1) AND status IN (0,1)),
  CONSTRAINT `chk_statement_item_level` CHECK (item_level >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报表科目定义表';

-- 报告与导入：按报告和科目保存长表事实数据；金额空值不填0，并保留来源行列和质量状态。
DROP TABLE IF EXISTS `report_item`;
CREATE TABLE `report_item` (
  `item_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '科目明细主键',
  `report_id` BIGINT NOT NULL COMMENT '关联报告',
  `item_def_id` BIGINT NOT NULL COMMENT '标准科目定义',
  `item_code` VARCHAR(40) NOT NULL COMMENT '科目编码快照',
  `item_name` VARCHAR(128) NOT NULL COMMENT '科目名称快照',
  `parent_code` VARCHAR(40) NULL DEFAULT NULL COMMENT '父级科目编码快照',
  `item_level` TINYINT NOT NULL DEFAULT 1 COMMENT '科目层级快照',
  `amount` DECIMAL(20,4) NULL DEFAULT NULL COMMENT '原始金额或每股数值，空白保持NULL',
  `unit` VARCHAR(16) NOT NULL DEFAULT '元' COMMENT '金额单位或元/股',
  `report_year` SMALLINT NOT NULL COMMENT '报告年度',
  `source_row_no` INT NOT NULL COMMENT '源文件行号',
  `source_column_no` SMALLINT NOT NULL COMMENT '源数据列号，B列为2',
  `source` VARCHAR(255) NULL DEFAULT NULL COMMENT '数据来源文件或说明',
  `quality_status` VARCHAR(16) NOT NULL DEFAULT 'VALID' COMMENT '质量状态：VALID/EMPTY/INVALID/WARNING',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`item_id`),
  UNIQUE KEY `uk_report_item_fact` (`report_id`, `item_def_id`),
  KEY `idx_report_item_code_year` (`item_code`, `report_year`),
  KEY `idx_report_item_quality` (`quality_status`),
  KEY `idx_report_item_item_def_id` (`item_def_id`),
  CONSTRAINT `fk_report_item_report_id_financial_report` FOREIGN KEY (`report_id`) REFERENCES `financial_report` (`report_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_report_item_item_def_id_statement_item_def` FOREIGN KEY (`item_def_id`) REFERENCES `statement_item_def` (`item_def_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_report_item_year` CHECK (report_year BETWEEN 1900 AND 2100),
  CONSTRAINT `chk_report_item_level` CHECK (item_level >= 1),
  CONSTRAINT `chk_report_item_source` CHECK (source_row_no >= 0 AND source_column_no >= 2),
  CONSTRAINT `chk_report_item_quality` CHECK (quality_status IN ('VALID','EMPTY','INVALID','WARNING'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='财务报表科目明细表';

-- 指标与预警：保存按统一公式计算的期间指标，支持看板、趋势、评分和AI引用。
DROP TABLE IF EXISTS `financial_indicator`;
CREATE TABLE `financial_indicator` (
  `indicator_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '指标主键',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `report_date` DATE NOT NULL COMMENT '指标对应报告日期',
  `report_year` SMALLINT NOT NULL COMMENT '报告年度',
  `report_type` VARCHAR(16) NOT NULL COMMENT '期间类型：Q1/H1/Q3/ANNUAL',
  `report_scope` VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN' COMMENT '报表口径',
  `indicator_code` VARCHAR(40) NOT NULL COMMENT '指标编码',
  `indicator_name` VARCHAR(64) NOT NULL COMMENT '指标名称',
  `indicator_value` DECIMAL(20,6) NULL DEFAULT NULL COMMENT '指标值，无法计算时为NULL',
  `unit` VARCHAR(16) NULL DEFAULT NULL COMMENT '单位：%、倍、次等',
  `calc_formula` VARCHAR(500) NULL DEFAULT NULL COMMENT '计算公式与口径',
  `calc_version` VARCHAR(16) NOT NULL DEFAULT 'v1.0' COMMENT '计算模型版本',
  `calc_status` VARCHAR(16) NOT NULL DEFAULT 'SUCCESS' COMMENT '计算状态：SUCCESS/FAILED',
  `calculated_at` DATETIME NULL DEFAULT NULL COMMENT '计算完成时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`indicator_id`),
  UNIQUE KEY `uk_financial_indicator_period` (`company_id`, `indicator_code`, `report_date`, `report_scope`),
  KEY `idx_indicator_trend` (`company_id`, `indicator_code`, `report_type`, `report_date`),
  KEY `idx_indicator_year` (`report_year`, `indicator_code`),
  CONSTRAINT `fk_financial_indicator_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_indicator_year` CHECK (report_year BETWEEN 1900 AND 2100),
  CONSTRAINT `chk_indicator_report_type` CHECK (report_type IN ('Q1','H1','Q3','ANNUAL')),
  CONSTRAINT `chk_indicator_scope` CHECK (report_scope IN ('UNKNOWN','CONSOLIDATED','PARENT')),
  CONSTRAINT `chk_indicator_status` CHECK (calc_status IN ('SUCCESS','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='财务指标数据表';

-- 指标与预警：保存阈值触发的预警、规则快照和处理状态；已读通知不取消预警。
DROP TABLE IF EXISTS `indicator_alert`;
CREATE TABLE `indicator_alert` (
  `alert_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '预警主键',
  `indicator_id` BIGINT NOT NULL COMMENT '财务指标',
  `param_id` BIGINT NULL DEFAULT NULL COMMENT '阈值参数',
  `alert_level` VARCHAR(16) NOT NULL DEFAULT 'WARNING' COMMENT '预警级别：INFO/WARNING/CRITICAL',
  `threshold_value` DECIMAL(20,6) NULL DEFAULT NULL COMMENT '触发时阈值',
  `actual_value` DECIMAL(20,6) NULL DEFAULT NULL COMMENT '触发时指标值',
  `rule_snapshot` JSON NULL DEFAULT NULL COMMENT '触发时规则快照',
  `alert_message` VARCHAR(1000) NOT NULL COMMENT '预警说明，不含投资建议',
  `alert_status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/ACKNOWLEDGED/RESOLVED',
  `triggered_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '触发时间',
  `handled_by` BIGINT NULL DEFAULT NULL COMMENT '处理人',
  `handled_at` DATETIME NULL DEFAULT NULL COMMENT '处理时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`alert_id`),
  KEY `idx_alert_indicator` (`indicator_id`),
  KEY `idx_alert_status_time` (`alert_status`, `triggered_at`),
  KEY `idx_indicator_alert_param_id` (`param_id`),
  KEY `idx_indicator_alert_handled_by` (`handled_by`),
  CONSTRAINT `fk_indicator_alert_indicator_id_financial_indicator` FOREIGN KEY (`indicator_id`) REFERENCES `financial_indicator` (`indicator_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_indicator_alert_param_id_sys_param` FOREIGN KEY (`param_id`) REFERENCES `sys_param` (`param_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_indicator_alert_handled_by_sys_user` FOREIGN KEY (`handled_by`) REFERENCES `sys_user` (`user_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_alert_level` CHECK (alert_level IN ('INFO','WARNING','CRITICAL')),
  CONSTRAINT `chk_alert_status` CHECK (alert_status IN ('PENDING','ACKNOWLEDGED','RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='异常指标预警表';

-- 分析与对话：保存用户的分析公司、年度区间、共享范围和方案说明。
DROP TABLE IF EXISTS `analysis_plan`;
CREATE TABLE `analysis_plan` (
  `plan_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '方案主键',
  `user_id` BIGINT NOT NULL COMMENT '创建人',
  `company_id` BIGINT NULL DEFAULT NULL COMMENT '默认分析公司',
  `plan_name` VARCHAR(64) NOT NULL COMMENT '方案名称',
  `plan_desc` VARCHAR(500) NULL DEFAULT NULL COMMENT '方案描述',
  `year_start` SMALLINT NULL DEFAULT NULL COMMENT '起始年度',
  `year_end` SMALLINT NULL DEFAULT NULL COMMENT '结束年度',
  `share_scope` TINYINT NOT NULL DEFAULT 0 COMMENT '共享范围：0私有，1共享',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`plan_id`),
  KEY `idx_analysis_plan_user` (`user_id`, `updated_at`),
  KEY `idx_analysis_plan_company_id` (`company_id`),
  CONSTRAINT `fk_analysis_plan_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_plan_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_analysis_plan_years` CHECK ((year_start IS NULL OR year_start BETWEEN 1900 AND 2100) AND (year_end IS NULL OR year_end BETWEEN 1900 AND 2100) AND (year_start IS NULL OR year_end IS NULL OR year_start <= year_end)),
  CONSTRAINT `chk_analysis_plan_share` CHECK (share_scope IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='自定义分析方案表';

-- 分析与对话：将方案与指标集合规范化关联，替代逗号分隔的指标ID字符串。
DROP TABLE IF EXISTS `analysis_plan_indicator`;
CREATE TABLE `analysis_plan_indicator` (
  `plan_item_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '方案指标主键',
  `plan_id` BIGINT NOT NULL COMMENT '分析方案',
  `indicator_code` VARCHAR(40) NOT NULL COMMENT '指标编码',
  `display_order` SMALLINT NOT NULL DEFAULT 1 COMMENT '展示顺序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`plan_item_id`),
  UNIQUE KEY `uk_analysis_plan_indicator` (`plan_id`, `indicator_code`),
  CONSTRAINT `fk_analysis_plan_indicator_plan_id_analysis_plan` FOREIGN KEY (`plan_id`) REFERENCES `analysis_plan` (`plan_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_plan_indicator_order` CHECK (display_order >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分析方案指标表';

-- 分析与对话：统一管理SQL或Hadoop分析任务的排队、执行、失败重试与取消状态。
DROP TABLE IF EXISTS `analysis_task`;
CREATE TABLE `analysis_task` (
  `task_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '任务主键',
  `task_no` VARCHAR(40) NOT NULL COMMENT '任务编号',
  `user_id` BIGINT NOT NULL COMMENT '发起人',
  `plan_id` BIGINT NULL DEFAULT NULL COMMENT '分析方案',
  `company_id` BIGINT NOT NULL COMMENT '分析公司',
  `task_type` VARCHAR(32) NOT NULL COMMENT '任务类型：CUSTOM/PROFITABILITY/OVERALL/COMPARE/SCORE',
  `year_start` SMALLINT NOT NULL COMMENT '起始年度',
  `year_end` SMALLINT NOT NULL COMMENT '结束年度',
  `engine_type` VARCHAR(16) NOT NULL DEFAULT 'SQL' COMMENT '执行引擎：SQL/HADOOP',
  `engine_job_id` VARCHAR(128) NULL DEFAULT NULL COMMENT '外部引擎作业ID',
  `status` VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/QUEUED/RUNNING/SUCCESS/FAILED/CANCELLED',
  `progress` DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '执行进度百分比',
  `retry_count` INT NOT NULL DEFAULT 0 COMMENT '已重试次数',
  `error_message` TEXT NULL DEFAULT NULL COMMENT '失败原因',
  `started_at` DATETIME NULL DEFAULT NULL COMMENT '开始时间',
  `finished_at` DATETIME NULL DEFAULT NULL COMMENT '完成时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`task_id`),
  UNIQUE KEY `uk_analysis_task_no` (`task_no`),
  KEY `idx_analysis_task_user_time` (`user_id`, `created_at`),
  KEY `idx_analysis_task_company` (`company_id`, `year_start`, `year_end`),
  KEY `idx_analysis_task_plan_id` (`plan_id`),
  KEY `idx_analysis_task_status` (`status`),
  CONSTRAINT `fk_analysis_task_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_task_plan_id_analysis_plan` FOREIGN KEY (`plan_id`) REFERENCES `analysis_plan` (`plan_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_task_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_analysis_task_years` CHECK (year_start BETWEEN 1900 AND 2100 AND year_end BETWEEN 1900 AND 2100 AND year_start <= year_end),
  CONSTRAINT `chk_analysis_task_engine` CHECK (engine_type IN ('SQL','HADOOP')),
  CONSTRAINT `chk_analysis_task_status` CHECK (status IN ('DRAFT','QUEUED','RUNNING','SUCCESS','FAILED','CANCELLED')),
  CONSTRAINT `chk_analysis_task_progress` CHECK (progress BETWEEN 0 AND 100),
  CONSTRAINT `chk_analysis_task_retry` CHECK (retry_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分析任务表';

-- 分析与对话：保存任务产生的指标结果、结构化来源、图表数据与文本结论。
DROP TABLE IF EXISTS `analysis_result`;
CREATE TABLE `analysis_result` (
  `result_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '结果主键',
  `task_id` BIGINT NOT NULL COMMENT '分析任务',
  `plan_id` BIGINT NULL DEFAULT NULL COMMENT '分析方案',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `indicator_id` BIGINT NULL DEFAULT NULL COMMENT '关联指标',
  `report_date` DATE NULL DEFAULT NULL COMMENT '结果对应报告日期',
  `report_year` SMALLINT NULL DEFAULT NULL COMMENT '报告年度',
  `indicator_code` VARCHAR(40) NULL DEFAULT NULL COMMENT '指标编码',
  `indicator_value` DECIMAL(20,6) NULL DEFAULT NULL COMMENT '指标结果值',
  `result_type` VARCHAR(32) NOT NULL DEFAULT 'CUSTOM' COMMENT '结果类型：CUSTOM/PROFITABILITY/OVERALL/COMPARE/SCORE',
  `result_json` JSON NULL DEFAULT NULL COMMENT '图表、评分明细与结构化来源引用JSON',
  `conclusion_text` TEXT NULL DEFAULT NULL COMMENT '文本结论摘要',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`result_id`),
  KEY `idx_analysis_result_task` (`task_id`),
  KEY `idx_analysis_result_company_year` (`company_id`, `report_year`),
  KEY `idx_analysis_result_plan_id` (`plan_id`),
  KEY `idx_analysis_result_indicator_id` (`indicator_id`),
  CONSTRAINT `fk_analysis_result_task_id_analysis_task` FOREIGN KEY (`task_id`) REFERENCES `analysis_task` (`task_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_result_plan_id_analysis_plan` FOREIGN KEY (`plan_id`) REFERENCES `analysis_plan` (`plan_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_result_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_result_indicator_id_financial_indicator` FOREIGN KEY (`indicator_id`) REFERENCES `financial_indicator` (`indicator_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_analysis_result_year` CHECK (report_year IS NULL OR report_year BETWEEN 1900 AND 2100),
  CONSTRAINT `chk_analysis_result_type` CHECK (result_type IN ('CUSTOM','PROFITABILITY','OVERALL','COMPARE','SCORE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分析结果表';

-- 分析与对话：记录按模板生成的分析报告文件，满足报告导出与历史留档需求。
DROP TABLE IF EXISTS `analysis_report`;
CREATE TABLE `analysis_report` (
  `report_file_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分析报告主键',
  `task_id` BIGINT NULL DEFAULT NULL COMMENT '关联分析任务',
  `user_id` BIGINT NOT NULL COMMENT '生成人',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `year_start` SMALLINT NULL DEFAULT NULL COMMENT '起始年度',
  `year_end` SMALLINT NULL DEFAULT NULL COMMENT '结束年度',
  `template_code` VARCHAR(32) NOT NULL COMMENT '报告模板编码',
  `file_path` VARCHAR(500) NULL DEFAULT NULL COMMENT '导出文件路径',
  `file_format` VARCHAR(8) NULL DEFAULT NULL COMMENT '文件格式：WORD/PDF/EXCEL',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`report_file_id`),
  KEY `idx_analysis_report_user_time` (`user_id`, `created_at`),
  KEY `idx_analysis_report_task_id` (`task_id`),
  KEY `idx_analysis_report_company_id` (`company_id`),
  CONSTRAINT `fk_analysis_report_task_id_analysis_task` FOREIGN KEY (`task_id`) REFERENCES `analysis_task` (`task_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_report_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_analysis_report_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_analysis_report_years` CHECK ((year_start IS NULL OR year_start BETWEEN 1900 AND 2100) AND (year_end IS NULL OR year_end BETWEEN 1900 AND 2100) AND (year_start IS NULL OR year_end IS NULL OR year_start <= year_end)),
  CONSTRAINT `chk_analysis_report_format` CHECK (file_format IS NULL OR file_format IN ('WORD','PDF','EXCEL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分析报告表';

-- 分析与对话：保存可复用的多公司、同指标、同年度区间对比配置。
DROP TABLE IF EXISTS `comparison_view`;
CREATE TABLE `comparison_view` (
  `view_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '对比视图主键',
  `user_id` BIGINT NOT NULL COMMENT '创建人',
  `view_name` VARCHAR(64) NOT NULL COMMENT '视图名称',
  `indicator_code` VARCHAR(40) NOT NULL COMMENT '对比指标编码',
  `year_start` SMALLINT NOT NULL COMMENT '起始年度',
  `year_end` SMALLINT NOT NULL COMMENT '结束年度',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`view_id`),
  KEY `idx_comparison_view_user` (`user_id`, `updated_at`),
  CONSTRAINT `fk_comparison_view_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_comparison_view_years` CHECK (year_start BETWEEN 1900 AND 2100 AND year_end BETWEEN 1900 AND 2100 AND year_start <= year_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='多公司对比视图表';

-- 分析与对话：保存对比视图中的2至5家公司及展示顺序，由应用校验公司数量。
DROP TABLE IF EXISTS `comparison_view_company`;
CREATE TABLE `comparison_view_company` (
  `view_company_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '视图公司主键',
  `view_id` BIGINT NOT NULL COMMENT '对比视图',
  `company_id` BIGINT NOT NULL COMMENT '公司主键',
  `display_order` SMALLINT NOT NULL COMMENT '展示顺序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`view_company_id`),
  UNIQUE KEY `uk_comparison_view_company` (`view_id`, `company_id`),
  UNIQUE KEY `uk_comparison_view_order` (`view_id`, `display_order`),
  KEY `idx_comparison_view_company_company_id` (`company_id`),
  CONSTRAINT `fk_comparison_view_company_view_id_comparison_view` FOREIGN KEY (`view_id`) REFERENCES `comparison_view` (`view_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_comparison_view_company_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_comparison_company_order` CHECK (display_order BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对比视图公司表';

-- 分析与对话：保存用户对话上下文、数据范围和是否加入历史会话的标记。
DROP TABLE IF EXISTS `chat_session`;
CREATE TABLE `chat_session` (
  `session_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话主键',
  `session_no` VARCHAR(40) NOT NULL COMMENT '会话编号',
  `user_id` BIGINT NOT NULL COMMENT '所属用户',
  `company_id` BIGINT NULL DEFAULT NULL COMMENT '默认数据公司',
  `report_id` BIGINT NULL DEFAULT NULL COMMENT '关联报表',
  `title` VARCHAR(128) NOT NULL COMMENT '会话标题',
  `year_start` SMALLINT NULL DEFAULT NULL COMMENT '数据起始年度',
  `year_end` SMALLINT NULL DEFAULT NULL COMMENT '数据结束年度',
  `is_saved` TINYINT NOT NULL DEFAULT 0 COMMENT '是否保存到历史会话：0否，1是',
  `message_count` INT NOT NULL DEFAULT 0 COMMENT '消息轮次统计',
  `last_message_at` DATETIME NULL DEFAULT NULL COMMENT '最近消息时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`session_id`),
  UNIQUE KEY `uk_chat_session_no` (`session_no`),
  KEY `idx_chat_session_user_history` (`user_id`, `is_saved`, `last_message_at`),
  KEY `idx_chat_session_company_id` (`company_id`),
  KEY `idx_chat_session_is_saved` (`is_saved`),
  CONSTRAINT `fk_chat_session_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_chat_session_company_id_company_info` FOREIGN KEY (`company_id`) REFERENCES `company_info` (`company_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_chat_session_report_id_financial_report` FOREIGN KEY (`report_id`) REFERENCES `financial_report` (`report_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_chat_session_years` CHECK ((year_start IS NULL OR year_start BETWEEN 1900 AND 2100) AND (year_end IS NULL OR year_end BETWEEN 1900 AND 2100) AND (year_start IS NULL OR year_end IS NULL OR year_start <= year_end)),
  CONSTRAINT `chk_chat_session_saved` CHECK (is_saved IN (0,1)),
  CONSTRAINT `chk_chat_session_count` CHECK (message_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='智能助手会话表';

-- 分析与对话：保存用户问题、AI纯文本回答及生成状态，消息按用户会话隔离。
DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message` (
  `message_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息主键',
  `session_id` BIGINT NOT NULL COMMENT '所属会话',
  `sequence_no` INT NOT NULL COMMENT '会话内消息序号',
  `message_role` VARCHAR(16) NOT NULL COMMENT '消息角色：USER/ASSISTANT/SYSTEM',
  `content` TEXT NOT NULL COMMENT '消息纯文本内容',
  `generation_status` VARCHAR(16) NOT NULL DEFAULT 'SUCCESS' COMMENT '生成状态：STREAMING/SUCCESS/FAILED',
  `model_name` VARCHAR(64) NULL DEFAULT NULL COMMENT '模型名称',
  `error_message` TEXT NULL DEFAULT NULL COMMENT '生成失败原因',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`message_id`),
  UNIQUE KEY `uk_chat_message_sequence` (`session_id`, `sequence_no`),
  CONSTRAINT `fk_chat_message_session_id_chat_session` FOREIGN KEY (`session_id`) REFERENCES `chat_session` (`session_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_chat_message_role` CHECK (message_role IN ('USER','ASSISTANT','SYSTEM')),
  CONSTRAINT `chk_chat_message_status` CHECK (generation_status IN ('STREAMING','SUCCESS','FAILED')),
  CONSTRAINT `chk_chat_message_sequence` CHECK (sequence_no >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='智能助手消息表';

-- 分析与对话：保存会话与所选报表的多对多关系，供智能问答按多张报表分析。
DROP TABLE IF EXISTS `chat_session_report`;
CREATE TABLE `chat_session_report` (
  `session_report_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话报表主键',
  `session_id` BIGINT NOT NULL COMMENT '所属会话',
  `report_id` BIGINT NOT NULL COMMENT '关联报表',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`session_report_id`),
  UNIQUE KEY `uk_chat_session_report` (`session_id`, `report_id`),
  KEY `idx_chat_session_report_report_id` (`report_id`),
  CONSTRAINT `fk_chat_session_report_session_id_chat_session` FOREIGN KEY (`session_id`) REFERENCES `chat_session` (`session_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_chat_session_report_report_id_financial_report` FOREIGN KEY (`report_id`) REFERENCES `financial_report` (`report_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话关联报表表';

-- 分析与对话：结构化记录AI回答引用的报表科目、指标或年报正文，保证来源可追溯。
DROP TABLE IF EXISTS `chat_source`;
CREATE TABLE `chat_source` (
  `source_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '来源引用主键',
  `message_id` BIGINT NOT NULL COMMENT 'AI消息',
  `source_type` VARCHAR(20) NOT NULL COMMENT '来源类型：REPORT_ITEM/INDICATOR/REPORT_TEXT',
  `report_id` BIGINT NULL DEFAULT NULL COMMENT '来源报告',
  `report_item_id` BIGINT NULL DEFAULT NULL COMMENT '来源科目明细',
  `indicator_id` BIGINT NULL DEFAULT NULL COMMENT '来源财务指标',
  `report_year` SMALLINT NULL DEFAULT NULL COMMENT '来源报告年度',
  `source_label` VARCHAR(255) NOT NULL COMMENT '来源标签',
  `source_excerpt` TEXT NULL DEFAULT NULL COMMENT '来源原文或数据摘要',
  `locator` JSON NULL DEFAULT NULL COMMENT '来源定位信息，如行列号或段落',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`source_id`),
  KEY `idx_chat_source_message` (`message_id`),
  KEY `idx_chat_source_report_id` (`report_id`),
  KEY `idx_chat_source_report_item_id` (`report_item_id`),
  KEY `idx_chat_source_indicator_id` (`indicator_id`),
  CONSTRAINT `fk_chat_source_message_id_chat_message` FOREIGN KEY (`message_id`) REFERENCES `chat_message` (`message_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_chat_source_report_id_financial_report` FOREIGN KEY (`report_id`) REFERENCES `financial_report` (`report_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_chat_source_report_item_id_report_item` FOREIGN KEY (`report_item_id`) REFERENCES `report_item` (`item_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_chat_source_indicator_id_financial_indicator` FOREIGN KEY (`indicator_id`) REFERENCES `financial_indicator` (`indicator_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_chat_source_type` CHECK (source_type IN ('REPORT_ITEM','INDICATOR','REPORT_TEXT')),
  CONSTRAINT `chk_chat_source_year` CHECK (report_year IS NULL OR report_year BETWEEN 1900 AND 2100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='智能助手来源引用表';

-- 消息与通知：保存管理员发布的系统公告及发布状态。
DROP TABLE IF EXISTS `sys_announcement`;
CREATE TABLE `sys_announcement` (
  `announcement_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '公告主键',
  `publisher_id` BIGINT NOT NULL COMMENT '发布人',
  `title` VARCHAR(128) NOT NULL COMMENT '公告标题',
  `content` TEXT NOT NULL COMMENT '公告正文',
  `status` VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/PUBLISHED/OFFLINE',
  `published_at` DATETIME NULL DEFAULT NULL COMMENT '发布时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`announcement_id`),
  KEY `idx_announcement_status_time` (`status`, `published_at`),
  KEY `idx_sys_announcement_publisher_id` (`publisher_id`),
  CONSTRAINT `fk_sys_announcement_publisher_id_sys_user` FOREIGN KEY (`publisher_id`) REFERENCES `sys_user` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_announcement_status` CHECK (status IN ('DRAFT','PUBLISHED','OFFLINE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统公告表';

-- 消息与通知：保存指标预警、数据就绪和系统公告的站内消息及已读状态。
DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `notification_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '通知主键',
  `user_id` BIGINT NOT NULL COMMENT '接收用户',
  `alert_id` BIGINT NULL DEFAULT NULL COMMENT '关联指标预警',
  `announcement_id` BIGINT NULL DEFAULT NULL COMMENT '关联系统公告',
  `notification_type` VARCHAR(16) NOT NULL COMMENT '类型：ALERT/IMPORT/ANNOUNCEMENT/SYSTEM',
  `title` VARCHAR(128) NOT NULL COMMENT '消息标题',
  `content` VARCHAR(1000) NOT NULL COMMENT '消息摘要',
  `related_url` VARCHAR(500) NULL DEFAULT NULL COMMENT '站内跳转地址',
  `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读：0否，1是',
  `read_at` DATETIME NULL DEFAULT NULL COMMENT '阅读时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`notification_id`),
  KEY `idx_notification_user_unread` (`user_id`, `is_read`, `created_at`),
  KEY `idx_notification_type` (`notification_type`),
  KEY `idx_notification_alert_id` (`alert_id`),
  KEY `idx_notification_announcement_id` (`announcement_id`),
  KEY `idx_notification_is_read` (`is_read`),
  CONSTRAINT `fk_notification_user_id_sys_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_notification_alert_id_indicator_alert` FOREIGN KEY (`alert_id`) REFERENCES `indicator_alert` (`alert_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_notification_announcement_id_sys_announcement` FOREIGN KEY (`announcement_id`) REFERENCES `sys_announcement` (`announcement_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_notification_type` CHECK (notification_type IN ('ALERT','IMPORT','ANNOUNCEMENT','SYSTEM')),
  CONSTRAINT `chk_notification_read` CHECK (is_read IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户消息通知表';

-- ----------------------------------------------------------------------------
-- 基础角色
-- ----------------------------------------------------------------------------
INSERT INTO `sys_role` (`role_code`, `role_name`, `description`, `status`) VALUES
  ('admin', '系统管理员', '全部管理权限、系统参数、用户权限和审计日志', 1),
  ('analyst', '财务分析师', '对话式分析、总体运行分析、看板和对比分析', 1),
  ('user', '普通用户', '授权范围内公司数据的只读分析与智能问答', 1),
  ('data', '数据管理员', '公司档案维护与财务报告导入', 1);

-- ----------------------------------------------------------------------------
-- 系统参数：页面年度范围与物理存储范围分离；评分权重合计1.00
-- ----------------------------------------------------------------------------
INSERT INTO `sys_param` (`param_key`, `param_name`, `param_value`, `param_type`, `value_min`, `value_max`, `description`) VALUES
  ('import.max_rows', '单次导入最大行数', '100000', 'NUMBER', 0, 100000, '服务端硬性上限，超过即拒绝'),
  ('report.year.min', '导入界面最小年度', '2005', 'NUMBER', 1900, 2100, '当前页面可选范围；物理模型兼容更早历史数据'),
  ('report.year.max', '导入界面最大年度', '2027', 'NUMBER', 1900, 2100, '当前页面可选范围；按年度维护'),
  ('session.timeout_minutes', '会话超时分钟数', '30', 'NUMBER', 1, 1440, '登录会话空闲超时时间'),
  ('score.weight.debt', '偿债能力评分权重', '0.25', 'NUMBER', 0, 1, '综合评分固定权重'),
  ('score.weight.operation', '营运能力评分权重', '0.20', 'NUMBER', 0, 1, '综合评分固定权重'),
  ('score.weight.growth', '成长能力评分权重', '0.15', 'NUMBER', 0, 1, '综合评分固定权重'),
  ('score.weight.profitability', '盈利能力评分权重', '0.25', 'NUMBER', 0, 1, '综合评分固定权重'),
  ('score.weight.cashflow', '现金流评分权重', '0.15', 'NUMBER', 0, 1, '综合评分固定权重'),
  ('alert.debt_ratio.max', '资产负债率预警上限', '70', 'NUMBER', 0, 100, '单位%，超过阈值生成关注预警'),
  ('alert.ar_turnover_yoy.min', '应收周转同比降幅阈值', '-20', 'NUMBER', -100, 0, '单位%，低于阈值生成关注预警'),
  ('alert.net_cash_ratio.min', '净现比预警下限', '1', 'NUMBER', 0, NULL, '经营活动现金流量净额/净利润，低于阈值提示');

-- ----------------------------------------------------------------------------
-- 指标字典：公式中的NULLIF用于零分母保护；无来源数据时结果保持NULL
-- ----------------------------------------------------------------------------
INSERT INTO `sys_dict` (`dict_type`, `item_code`, `item_name`, `sort_no`, `status`, `remark`) VALUES
  ('INDICATOR', 'GROSS_MARGIN', '毛利率', 1, 1, '公式：(营业收入-营业成本)/NULLIF(营业收入,0)*100；单位：%'),
  ('INDICATOR', 'NET_MARGIN', '净利率', 2, 1, '公式：净利润/NULLIF(营业收入,0)*100；单位：%'),
  ('INDICATOR', 'OPERATING_MARGIN', '营业利润率', 3, 1, '公式：营业利润/NULLIF(营业收入,0)*100；单位：%'),
  ('INDICATOR', 'ROA', '总资产收益率', 4, 1, '公式：净利润/NULLIF(平均总资产,0)*100；单位：%'),
  ('INDICATOR', 'ROE', '净资产收益率', 5, 1, '公式：归属于母公司所有者的净利润/NULLIF(平均归属于母公司股东权益,0)*100；单位：%'),
  ('INDICATOR', 'DEBT_RATIO', '资产负债率', 6, 1, '公式：负债合计/NULLIF(资产总计,0)*100；单位：%'),
  ('INDICATOR', 'CURRENT_RATIO', '流动比率', 7, 1, '公式：流动资产合计/NULLIF(流动负债合计,0)；单位：倍'),
  ('INDICATOR', 'QUICK_RATIO', '速动比率', 8, 1, '公式：(流动资产合计-存货)/NULLIF(流动负债合计,0)；单位：倍'),
  ('INDICATOR', 'TOTAL_ASSET_TURNOVER', '总资产周转率', 9, 1, '公式：营业收入/NULLIF(平均总资产,0)；单位：次'),
  ('INDICATOR', 'INVENTORY_TURNOVER', '存货周转率', 10, 1, '公式：营业成本/NULLIF(平均存货,0)；单位：次'),
  ('INDICATOR', 'AR_TURNOVER', '应收账款周转率', 11, 1, '公式：营业收入/NULLIF(平均应收账款,0)；单位：次'),
  ('INDICATOR', 'REVENUE_GROWTH', '营收增长率', 12, 1, '公式：(本期营业收入-上期营业收入)/NULLIF(ABS(上期营业收入),0)*100；单位：%'),
  ('INDICATOR', 'NET_PROFIT_GROWTH', '净利润增长率', 13, 1, '公式：(本期净利润-上期净利润)/NULLIF(ABS(上期净利润),0)*100；单位：%'),
  ('INDICATOR', 'TOTAL_ASSET_GROWTH', '总资产增长率', 14, 1, '公式：(期末资产总计-期初资产总计)/NULLIF(ABS(期初资产总计),0)*100；单位：%'),
  ('INDICATOR', 'NET_CASH_RATIO', '净现比', 15, 1, '公式：经营活动产生的现金流量净额/NULLIF(净利润,0)；单位：倍'),
  ('VALIDATION_RULE', 'BS_BALANCE', '资产总计=负债和所有者权益总计', 1, 1, '校验级别：ERROR；差异只记录，不自动调整源数据'),
  ('VALIDATION_RULE', 'CF_NET_INCREASE', '现金及现金等价物净增加额=经营+投资+筹资+汇率影响', 2, 1, '校验级别：ERROR；差异只记录，不自动调整源数据'),
  ('VALIDATION_RULE', 'CF_ENDING_CASH', '期末现金及现金等价物余额=净增加额+期初余额', 3, 1, '校验级别：ERROR；差异只记录，不自动调整源数据'),
  ('VALIDATION_RULE', 'CF_SUPPLEMENT', '补充资料经营活动产生现金流量净额≈主表经营活动产生的现金流量净额', 4, 1, '校验级别：WARNING；差异只记录，不自动调整源数据'),
  ('VALIDATION_RULE', 'BS_CF_CASH', '期末现金及现金等价物余额≈货币资金；附注差异仅预警', 5, 1, '校验级别：WARNING；差异只记录，不自动调整源数据'),
  ('VALIDATION_RULE', 'IS_CF_NET_PROFIT', '现金流量表补充资料净利润≈利润表净利润', 6, 1, '校验级别：WARNING；差异只记录，不自动调整源数据'),
  ('VALIDATION_RULE', 'PERIOD_BASIS', '利润表和现金流量表按累计口径使用，不与资产负债时点值混用', 7, 1, '校验级别：WARNING；差异只记录，不自动调整源数据');

-- ----------------------------------------------------------------------------
-- 三大报表标准行项目：BS 114行、IS 49行、CF 91行（含空标题行）
-- source_row_no保留源模板行号；is_section=1表示空标题行，金额应为NULL
-- ----------------------------------------------------------------------------
INSERT INTO `statement_item_def` (`statement_type`, `item_code`, `item_name`, `parent_code`, `item_level`, `section_name`, `source_row_no`, `display_order`, `default_unit`, `value_semantics`, `is_section`, `is_total`, `status`) VALUES
  ('BS', 'BS_001', '流动资产：', NULL, 1, '资产', 2, 1, '元', 'AMOUNT', 1, 0, 1),
  ('BS', 'BS_002', '货币资金', 'BS_001', 2, '资产', 3, 2, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_003', '结算备付金', 'BS_001', 2, '资产', 4, 3, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_004', '拆出资金', 'BS_001', 2, '资产', 5, 4, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_005', '交易性金融资产', 'BS_001', 2, '资产', 6, 5, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_006', '以公允价值计量且其变动计入当期损益的金融资产', 'BS_001', 2, '资产', 7, 6, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_007', '衍生金融资产', 'BS_001', 2, '资产', 8, 7, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_008', '应收票据', 'BS_001', 2, '资产', 9, 8, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_009', '应收账款', 'BS_001', 2, '资产', 10, 9, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_010', '预付款项', 'BS_001', 2, '资产', 11, 10, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_011', '应收保费', 'BS_001', 2, '资产', 12, 11, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_012', '应收分保账款', 'BS_001', 2, '资产', 13, 12, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_013', '应收分保合同准备金', 'BS_001', 2, '资产', 14, 13, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_014', '应收利息', 'BS_001', 2, '资产', 15, 14, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_015', '应收股利', 'BS_001', 2, '资产', 16, 15, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_016', '其他应收款', 'BS_001', 2, '资产', 17, 16, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_017', '应收出口退税', 'BS_001', 2, '资产', 18, 17, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_018', '应收补贴款', 'BS_001', 2, '资产', 19, 18, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_019', '应收保证金', 'BS_001', 2, '资产', 20, 19, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_020', '内部应收款', 'BS_001', 2, '资产', 21, 20, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_021', '买入返售金融资产', 'BS_001', 2, '资产', 22, 21, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_022', '存货', 'BS_001', 2, '资产', 23, 22, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_023', '待摊费用', 'BS_001', 2, '资产', 24, 23, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_024', '一年内到期的非流动资产', 'BS_001', 2, '资产', 25, 24, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_025', '其他流动资产', 'BS_001', 2, '资产', 26, 25, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_026', '流动资产合计', 'BS_001', 2, '资产', 27, 26, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_027', '非流动资产：', NULL, 1, '资产', 28, 27, '元', 'AMOUNT', 1, 0, 1),
  ('BS', 'BS_028', '发放贷款及垫款', 'BS_027', 2, '资产', 29, 28, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_029', '可供出售金融资产', 'BS_027', 2, '资产', 30, 29, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_030', '持有至到期投资', 'BS_027', 2, '资产', 31, 30, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_031', '长期应收款', 'BS_027', 2, '资产', 32, 31, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_032', '长期股权投资', 'BS_027', 2, '资产', 33, 32, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_033', '其他长期投资', 'BS_027', 2, '资产', 34, 33, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_034', '投资性房地产', 'BS_027', 2, '资产', 35, 34, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_035', '固定资产原值', 'BS_027', 2, '资产', 36, 35, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_036', '累计折旧', 'BS_027', 2, '资产', 37, 36, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_037', '固定资产净值', 'BS_027', 2, '资产', 38, 37, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_038', '固定资产减值准备', 'BS_027', 2, '资产', 39, 38, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_039', '固定资产', 'BS_027', 2, '资产', 40, 39, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_040', '在建工程', 'BS_027', 2, '资产', 41, 40, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_041', '工程物资', 'BS_027', 2, '资产', 42, 41, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_042', '固定资产清理', 'BS_027', 2, '资产', 43, 42, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_043', '生产性生物资产', 'BS_027', 2, '资产', 44, 43, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_044', '公益性生物资产', 'BS_027', 2, '资产', 45, 44, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_045', '油气资产', 'BS_027', 2, '资产', 46, 45, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_046', '无形资产', 'BS_027', 2, '资产', 47, 46, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_047', '开发支出', 'BS_027', 2, '资产', 48, 47, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_048', '商誉', 'BS_027', 2, '资产', 49, 48, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_049', '长期待摊费用', 'BS_027', 2, '资产', 50, 49, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_050', '股权分置流通权', 'BS_027', 2, '资产', 51, 50, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_051', '递延所得税资产', 'BS_027', 2, '资产', 52, 51, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_052', '其他非流动资产', 'BS_027', 2, '资产', 53, 52, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_053', '非流动资产合计', 'BS_027', 2, '资产', 54, 53, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_054', '资产总计', NULL, 1, '资产', 55, 54, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_055', '流动负债：', NULL, 1, '负债', 56, 55, '元', 'AMOUNT', 1, 0, 1),
  ('BS', 'BS_056', '短期借款', 'BS_055', 2, '负债', 57, 56, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_057', '向中央银行借款', 'BS_055', 2, '负债', 58, 57, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_058', '吸收存款及同业存放', 'BS_055', 2, '负债', 59, 58, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_059', '拆入资金', 'BS_055', 2, '负债', 60, 59, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_060', '交易性金融负债', 'BS_055', 2, '负债', 61, 60, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_061', '以公允价值计量且其变动计入当期损益的金融负债', 'BS_055', 2, '负债', 62, 61, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_062', '衍生金融负债', 'BS_055', 2, '负债', 63, 62, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_063', '应付票据', 'BS_055', 2, '负债', 64, 63, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_064', '应付账款', 'BS_055', 2, '负债', 65, 64, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_065', '预收账款', 'BS_055', 2, '负债', 66, 65, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_066', '卖出回购金融资产款', 'BS_055', 2, '负债', 67, 66, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_067', '应付手续费及佣金', 'BS_055', 2, '负债', 68, 67, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_068', '应付职工薪酬', 'BS_055', 2, '负债', 69, 68, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_069', '应交税费', 'BS_055', 2, '负债', 70, 69, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_070', '应付利息', 'BS_055', 2, '负债', 71, 70, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_071', '应付股利', 'BS_055', 2, '负债', 72, 71, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_072', '其他应交款', 'BS_055', 2, '负债', 73, 72, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_073', '应付保证金', 'BS_055', 2, '负债', 74, 73, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_074', '内部应付款', 'BS_055', 2, '负债', 75, 74, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_075', '其他应付款', 'BS_055', 2, '负债', 76, 75, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_076', '预提费用', 'BS_055', 2, '负债', 77, 76, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_077', '预计流动负债', 'BS_055', 2, '负债', 78, 77, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_078', '应付分保账款', 'BS_055', 2, '负债', 79, 78, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_079', '保险合同准备金', 'BS_055', 2, '负债', 80, 79, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_080', '代理买卖证券款', 'BS_055', 2, '负债', 81, 80, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_081', '代理承销证券款', 'BS_055', 2, '负债', 82, 81, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_082', '国际票证结算', 'BS_055', 2, '负债', 83, 82, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_083', '国内票证结算', 'BS_055', 2, '负债', 84, 83, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_084', '递延收益', 'BS_055', 2, '负债', 85, 84, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_085', '应付短期债券', 'BS_055', 2, '负债', 86, 85, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_086', '一年内到期的非流动负债', 'BS_055', 2, '负债', 87, 86, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_087', '其他流动负债', 'BS_055', 2, '负债', 88, 87, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_088', '流动负债合计', 'BS_055', 2, '负债', 89, 88, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_089', '非流动负债：', NULL, 1, '负债', 90, 89, '元', 'AMOUNT', 1, 0, 1),
  ('BS', 'BS_090', '长期借款', 'BS_089', 2, '负债', 91, 90, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_091', '应付债券', 'BS_089', 2, '负债', 92, 91, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_092', '长期应付款', 'BS_089', 2, '负债', 93, 92, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_093', '长期应付职工薪酬', 'BS_089', 2, '负债', 94, 93, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_094', '专项应付款', 'BS_089', 2, '负债', 95, 94, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_095', '预计非流动负债', 'BS_089', 2, '负债', 96, 95, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_096', '递延所得税负债', 'BS_089', 2, '负债', 97, 96, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_097', '长期递延收益', 'BS_089', 2, '负债', 98, 97, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_098', '其他非流动负债', 'BS_089', 2, '负债', 99, 98, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_099', '非流动负债合计', 'BS_089', 2, '负债', 100, 99, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_100', '负债合计', NULL, 1, '负债', 101, 100, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_101', '所有者权益（或股东权益）：', NULL, 1, '所有者权益', 102, 101, '元', 'AMOUNT', 1, 0, 1),
  ('BS', 'BS_102', '实收资本（或股本）', 'BS_101', 2, '所有者权益', 103, 102, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_103', '资本公积', 'BS_101', 2, '所有者权益', 104, 103, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_104', '减：库存股', 'BS_101', 2, '所有者权益', 105, 104, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_105', '盈余公积', 'BS_101', 2, '所有者权益', 106, 105, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_106', '一般风险准备', 'BS_101', 2, '所有者权益', 107, 106, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_107', '未确定的投资损失', 'BS_101', 2, '所有者权益', 108, 107, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_108', '未分配利润', 'BS_101', 2, '所有者权益', 109, 108, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_109', '拟分配现金股利', 'BS_101', 2, '所有者权益', 110, 109, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_110', '外币报表折算差额', 'BS_101', 2, '所有者权益', 111, 110, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_111', '归属于母公司股东权益合计', 'BS_101', 2, '所有者权益', 112, 111, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_112', '少数股东权益', 'BS_101', 2, '所有者权益', 113, 112, '元', 'AMOUNT', 0, 0, 1),
  ('BS', 'BS_113', '所有者权益（或股东权益）合计', 'BS_101', 2, '所有者权益', 114, 113, '元', 'AMOUNT', 0, 1, 1),
  ('BS', 'BS_114', '负债和所有者权益（或股东权益）总计', NULL, 1, '负债和所有者权益', 115, 114, '元', 'AMOUNT', 0, 1, 1),
  ('IS', 'IS_001', '一、营业总收入', NULL, 1, '利润表', 2, 1, '元', 'AMOUNT', 0, 1, 1),
  ('IS', 'IS_002', '营业收入', 'IS_001', 2, '利润表', 3, 2, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_003', '利息收入', 'IS_001', 2, '利润表', 4, 3, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_004', '已赚保费', 'IS_001', 2, '利润表', 5, 4, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_005', '手续费及佣金收入', 'IS_001', 2, '利润表', 6, 5, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_006', '房地产销售收入', 'IS_001', 2, '利润表', 7, 6, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_007', '其他业务收入', 'IS_001', 2, '利润表', 8, 7, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_008', '二、营业总成本', NULL, 1, '利润表', 9, 8, '元', 'AMOUNT', 0, 1, 1),
  ('IS', 'IS_009', '营业成本', 'IS_008', 2, '利润表', 10, 9, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_010', '利息支出', 'IS_008', 2, '利润表', 11, 10, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_011', '手续费及佣金支出', 'IS_008', 2, '利润表', 12, 11, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_012', '房地产销售成本', 'IS_008', 2, '利润表', 13, 12, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_013', '研发费用', 'IS_008', 2, '利润表', 14, 13, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_014', '退保金', 'IS_008', 2, '利润表', 15, 14, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_015', '赔付支出净额', 'IS_008', 2, '利润表', 16, 15, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_016', '提取保险合同准备金净额', 'IS_008', 2, '利润表', 17, 16, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_017', '保单红利支出', 'IS_008', 2, '利润表', 18, 17, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_018', '分保费用', 'IS_008', 2, '利润表', 19, 18, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_019', '其他业务成本', 'IS_008', 2, '利润表', 20, 19, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_020', '营业税金及附加', 'IS_008', 2, '利润表', 21, 20, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_021', '销售费用', 'IS_008', 2, '利润表', 22, 21, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_022', '管理费用', 'IS_008', 2, '利润表', 23, 22, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_023', '财务费用', 'IS_008', 2, '利润表', 24, 23, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_024', '资产减值损失', 'IS_008', 2, '利润表', 25, 24, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_025', '公允价值变动收益', NULL, 1, '利润表', 26, 25, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_026', '投资收益', NULL, 1, '利润表', 27, 26, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_027', '其中:对联营企业和合营企业的投资收益', 'IS_026', 2, '利润表', 28, 27, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_028', '汇兑收益', NULL, 1, '利润表', 29, 28, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_029', '期货损益', NULL, 1, '利润表', 30, 29, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_030', '托管收益', NULL, 1, '利润表', 31, 30, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_031', '补贴收入', NULL, 1, '利润表', 32, 31, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_032', '其他业务利润', NULL, 1, '利润表', 33, 32, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_033', '三、营业利润', NULL, 1, '利润表', 34, 33, '元', 'AMOUNT', 0, 1, 1),
  ('IS', 'IS_034', '营业外收入', NULL, 1, '利润表', 35, 34, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_035', '营业外支出', NULL, 1, '利润表', 36, 35, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_036', '非流动资产处置损失', 'IS_035', 2, '利润表', 37, 36, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_037', '四、利润总额', NULL, 1, '利润表', 38, 37, '元', 'AMOUNT', 0, 1, 1),
  ('IS', 'IS_038', '所得税费用', NULL, 1, '利润表', 39, 38, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_039', '未确认投资损失', NULL, 1, '利润表', 40, 39, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_040', '五、净利润', NULL, 1, '利润表', 41, 40, '元', 'AMOUNT', 0, 1, 1),
  ('IS', 'IS_041', '归属于母公司所有者的净利润', 'IS_040', 2, '利润表', 42, 41, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_042', '少数股东损益', 'IS_040', 2, '利润表', 43, 42, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_043', '六、每股收益', NULL, 1, '利润表', 44, 43, '元', 'AMOUNT', 1, 0, 1),
  ('IS', 'IS_044', '(一) 基本每股收益', 'IS_043', 2, '利润表', 45, 44, '元/股', 'PER_SHARE', 0, 0, 1),
  ('IS', 'IS_045', '(二) 稀释每股收益', 'IS_043', 2, '利润表', 46, 45, '元/股', 'PER_SHARE', 0, 0, 1),
  ('IS', 'IS_046', '七、其他综合收益', NULL, 1, '利润表', 47, 46, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_047', '八、综合收益总额', NULL, 1, '利润表', 48, 47, '元', 'AMOUNT', 0, 1, 1),
  ('IS', 'IS_048', '归属于母公司所有者的综合收益总额', 'IS_047', 2, '利润表', 49, 48, '元', 'AMOUNT', 0, 0, 1),
  ('IS', 'IS_049', '归属于少数股东的综合收益总额', 'IS_047', 2, '利润表', 50, 49, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_001', '一、经营活动产生的现金流量：', NULL, 1, '经营活动', 2, 1, '元', 'AMOUNT', 1, 0, 1),
  ('CF', 'CF_002', '销售商品、提供劳务收到的现金', 'CF_001', 2, '经营活动', 3, 2, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_003', '客户存款和同业存放款项净增加额', 'CF_001', 2, '经营活动', 4, 3, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_004', '向中央银行借款净增加额', 'CF_001', 2, '经营活动', 5, 4, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_005', '向其他金融机构拆入资金净增加额', 'CF_001', 2, '经营活动', 6, 5, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_006', '收到原保险合同保费取得的现金', 'CF_001', 2, '经营活动', 7, 6, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_007', '收到再保险业务现金净额', 'CF_001', 2, '经营活动', 8, 7, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_008', '保户储金及投资款净增加额', 'CF_001', 2, '经营活动', 9, 8, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_009', '处置交易性金融资产净增加额', 'CF_001', 2, '经营活动', 10, 9, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_010', '收取利息、手续费及佣金的现金', 'CF_001', 2, '经营活动', 11, 10, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_011', '拆入资金净增加额', 'CF_001', 2, '经营活动', 12, 11, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_012', '回购业务资金净增加额', 'CF_001', 2, '经营活动', 13, 12, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_013', '收到的税费返还', 'CF_001', 2, '经营活动', 14, 13, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_014', '收到的其他与经营活动有关的现金', 'CF_001', 2, '经营活动', 15, 14, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_015', '经营活动现金流入小计', 'CF_001', 2, '经营活动', 16, 15, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_016', '购买商品、接受劳务支付的现金', 'CF_001', 2, '经营活动', 17, 16, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_017', '客户贷款及垫款净增加额', 'CF_001', 2, '经营活动', 18, 17, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_018', '存放中央银行和同业款项净增加额', 'CF_001', 2, '经营活动', 19, 18, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_019', '支付原保险合同赔付款项的现金', 'CF_001', 2, '经营活动', 20, 19, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_020', '支付利息、手续费及佣金的现金', 'CF_001', 2, '经营活动', 21, 20, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_021', '支付保单红利的现金', 'CF_001', 2, '经营活动', 22, 21, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_022', '支付给职工以及为职工支付的现金', 'CF_001', 2, '经营活动', 23, 22, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_023', '支付的各项税费', 'CF_001', 2, '经营活动', 24, 23, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_024', '支付的其他与经营活动有关的现金', 'CF_001', 2, '经营活动', 25, 24, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_025', '经营活动现金流出小计', 'CF_001', 2, '经营活动', 26, 25, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_026', '经营活动产生的现金流量净额', 'CF_001', 2, '经营活动', 27, 26, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_027', '二、投资活动产生的现金流量：', NULL, 1, '投资活动', 28, 27, '元', 'AMOUNT', 1, 0, 1),
  ('CF', 'CF_028', '收回投资所收到的现金', 'CF_027', 2, '投资活动', 29, 28, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_029', '取得投资收益所收到的现金', 'CF_027', 2, '投资活动', 30, 29, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_030', '处置固定资产、无形资产和其他长期资产所收回的现金净额', 'CF_027', 2, '投资活动', 31, 30, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_031', '处置子公司及其他营业单位收到的现金净额', 'CF_027', 2, '投资活动', 32, 31, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_032', '收到的其他与投资活动有关的现金', 'CF_027', 2, '投资活动', 33, 32, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_033', '投资活动现金流入小计', 'CF_027', 2, '投资活动', 34, 33, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_034', '购建固定资产、无形资产和其他长期资产所支付的现金', 'CF_027', 2, '投资活动', 35, 34, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_035', '投资所支付的现金', 'CF_027', 2, '投资活动', 36, 35, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_036', '质押贷款净增加额', 'CF_027', 2, '投资活动', 37, 36, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_037', '取得子公司及其他营业单位支付的现金净额', 'CF_027', 2, '投资活动', 38, 37, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_038', '支付的其他与投资活动有关的现金', 'CF_027', 2, '投资活动', 39, 38, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_039', '投资活动现金流出小计', 'CF_027', 2, '投资活动', 40, 39, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_040', '投资活动产生的现金流量净额', 'CF_027', 2, '投资活动', 41, 40, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_041', '三、筹资活动产生的现金流量：', NULL, 1, '筹资活动', 42, 41, '元', 'AMOUNT', 1, 0, 1),
  ('CF', 'CF_042', '吸收投资收到的现金', 'CF_041', 2, '筹资活动', 43, 42, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_043', '其中：子公司吸收少数股东投资收到的现金', 'CF_042', 3, '筹资活动', 44, 43, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_044', '取得借款收到的现金', 'CF_041', 2, '筹资活动', 45, 44, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_045', '发行债券收到的现金', 'CF_041', 2, '筹资活动', 46, 45, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_046', '收到其他与筹资活动有关的现金', 'CF_041', 2, '筹资活动', 47, 46, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_047', '筹资活动现金流入小计', 'CF_041', 2, '筹资活动', 48, 47, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_048', '偿还债务支付的现金', 'CF_041', 2, '筹资活动', 49, 48, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_049', '分配股利、利润或偿付利息所支付的现金', 'CF_041', 2, '筹资活动', 50, 49, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_050', '其中：子公司支付给少数股东的股利、利润', 'CF_049', 3, '筹资活动', 51, 50, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_051', '支付其他与筹资活动有关的现金', 'CF_041', 2, '筹资活动', 52, 51, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_052', '筹资活动现金流出小计', 'CF_041', 2, '筹资活动', 53, 52, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_053', '筹资活动产生的现金流量净额', 'CF_041', 2, '筹资活动', 54, 53, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_054', '四、汇率变动对现金及现金等价物的影响', NULL, 1, '现金净变动', 55, 54, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_055', '五、现金及现金等价物净增加额', NULL, 1, '现金净变动', 56, 55, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_056', '加:期初现金及现金等价物余额', 'CF_055', 2, '现金净变动', 57, 56, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_057', '六、期末现金及现金等价物余额', NULL, 1, '现金净变动', 58, 57, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_058', '补充资料：', NULL, 1, '补充资料', 59, 58, '元', 'AMOUNT', 1, 0, 1),
  ('CF', 'CF_059', '净利润', 'CF_058', 2, '补充资料', 60, 59, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_060', '少数股东权益', 'CF_058', 2, '补充资料', 61, 60, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_061', '未确认的投资损失', 'CF_058', 2, '补充资料', 62, 61, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_062', '资产减值准备', 'CF_058', 2, '补充资料', 63, 62, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_063', '固定资产折旧、油气资产折耗、生产性物资折旧', 'CF_058', 2, '补充资料', 64, 63, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_064', '无形资产摊销', 'CF_058', 2, '补充资料', 65, 64, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_065', '长期待摊费用摊销', 'CF_058', 2, '补充资料', 66, 65, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_066', '待摊费用的减少', 'CF_058', 2, '补充资料', 67, 66, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_067', '预提费用的增加', 'CF_058', 2, '补充资料', 68, 67, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_068', '处置固定资产、无形资产和其他长期资产的损失', 'CF_058', 2, '补充资料', 69, 68, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_069', '固定资产报废损失', 'CF_058', 2, '补充资料', 70, 69, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_070', '公允价值变动损失', 'CF_058', 2, '补充资料', 71, 70, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_071', '递延收益增加（减：减少）', 'CF_058', 2, '补充资料', 72, 71, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_072', '预计负债', 'CF_058', 2, '补充资料', 73, 72, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_073', '财务费用', 'CF_058', 2, '补充资料', 74, 73, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_074', '投资损失', 'CF_058', 2, '补充资料', 75, 74, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_075', '递延所得税资产减少', 'CF_058', 2, '补充资料', 76, 75, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_076', '递延所得税负债增加', 'CF_058', 2, '补充资料', 77, 76, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_077', '存货的减少', 'CF_058', 2, '补充资料', 78, 77, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_078', '经营性应收项目的减少', 'CF_058', 2, '补充资料', 79, 78, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_079', '经营性应付项目的增加', 'CF_058', 2, '补充资料', 80, 79, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_080', '已完工尚未结算款的减少(减:增加)', 'CF_058', 2, '补充资料', 81, 80, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_081', '已结算尚未完工款的增加(减:减少)', 'CF_058', 2, '补充资料', 82, 81, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_082', '其他', 'CF_058', 2, '补充资料', 83, 82, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_083', '经营活动产生现金流量净额', 'CF_058', 2, '补充资料', 84, 83, '元', 'AMOUNT', 0, 1, 1),
  ('CF', 'CF_084', '债务转为资本', 'CF_058', 2, '补充资料', 85, 84, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_085', '一年内到期的可转换公司债券', 'CF_058', 2, '补充资料', 86, 85, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_086', '融资租入固定资产', 'CF_058', 2, '补充资料', 87, 86, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_087', '现金的期末余额', 'CF_058', 2, '补充资料', 88, 87, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_088', '现金的期初余额', 'CF_058', 2, '补充资料', 89, 88, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_089', '现金等价物的期末余额', 'CF_058', 2, '补充资料', 90, 89, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_090', '现金等价物的期初余额', 'CF_058', 2, '补充资料', 91, 90, '元', 'AMOUNT', 0, 0, 1),
  ('CF', 'CF_091', '现金及现金等价物的净增加额', 'CF_058', 2, '补充资料', 92, 91, '元', 'AMOUNT', 0, 1, 1);

-- ----------------------------------------------------------------------------
-- 查询视图：报表明细追溯、公司年度完整度、指标趋势
-- ----------------------------------------------------------------------------
CREATE VIEW `v_report_item_detail` AS
SELECT
  c.`company_id`, c.`stock_code`, c.`company_name`,
  r.`report_id`, r.`report_date`, r.`report_year`, r.`report_type`,
  r.`statement_type`, r.`report_scope`, r.`value_basis`, r.`data_status`,
  i.`item_id`, i.`item_code`, i.`item_name`, i.`parent_code`, i.`item_level`,
  d.`section_name`, d.`value_semantics`, i.`amount`, i.`unit`,
  i.`source_row_no`, i.`source_column_no`, i.`source`, i.`quality_status`
FROM `report_item` i
JOIN `financial_report` r ON r.`report_id` = i.`report_id`
JOIN `company_info` c ON c.`company_id` = r.`company_id`
JOIN `statement_item_def` d ON d.`item_def_id` = i.`item_def_id`;

CREATE VIEW `v_company_data_completeness` AS
SELECT
  c.`company_id`, c.`stock_code`, c.`company_name`,
  COUNT(DISTINCT s.`report_year`) AS `coverage_year_count`,
  COALESCE(SUM(s.`require_bs` + s.`require_is` + s.`require_cf`), 0) AS `expected_report_count`,
  COUNT(DISTINCT CASE WHEN r.`report_id` IS NOT NULL
    THEN CONCAT(s.`report_year`, '-', r.`statement_type`) END) AS `imported_report_count`,
  CASE WHEN COALESCE(SUM(s.`require_bs` + s.`require_is` + s.`require_cf`), 0) = 0 THEN NULL
    ELSE ROUND(
      COUNT(DISTINCT CASE WHEN r.`report_id` IS NOT NULL
        THEN CONCAT(s.`report_year`, '-', r.`statement_type`) END) * 100.0 /
      SUM(s.`require_bs` + s.`require_is` + s.`require_cf`), 2)
  END AS `completeness_pct`
FROM `company_info` c
LEFT JOIN `company_year_scope` s ON s.`company_id` = c.`company_id`
LEFT JOIN `financial_report` r
  ON r.`company_id` = c.`company_id`
 AND r.`report_year` = s.`report_year`
 AND r.`report_type` = 'ANNUAL'
 AND r.`data_status` = 1
 AND ((r.`statement_type` = 'BS' AND s.`require_bs` = 1)
   OR (r.`statement_type` = 'IS' AND s.`require_is` = 1)
   OR (r.`statement_type` = 'CF' AND s.`require_cf` = 1))
GROUP BY c.`company_id`, c.`stock_code`, c.`company_name`;

CREATE VIEW `v_financial_indicator_trend` AS
WITH trend_base AS (
  SELECT
    i.*,
    LAG(i.`indicator_value`) OVER (
      PARTITION BY i.`company_id`, i.`indicator_code`, i.`report_type`, i.`report_scope`
      ORDER BY i.`report_date`, i.`indicator_id`
    ) AS `previous_value`
  FROM `financial_indicator` i
  WHERE i.`calc_status` = 'SUCCESS'
)
SELECT
  `indicator_id`, `company_id`, `report_date`, `report_year`, `report_type`, `report_scope`,
  `indicator_code`, `indicator_name`, `indicator_value`, `unit`, `calc_formula`, `calc_version`,
  `previous_value`, `indicator_value` - `previous_value` AS `change_value`,
  CASE WHEN `previous_value` IS NULL OR `previous_value` = 0 THEN NULL
    ELSE ROUND((`indicator_value` - `previous_value`) / ABS(`previous_value`) * 100, 4)
  END AS `change_pct`,
  `calculated_at`, `created_at`
FROM trend_base;

-- 初始化完成。业务报表金额由导入程序写入，不在本脚本中虚构样例数据。