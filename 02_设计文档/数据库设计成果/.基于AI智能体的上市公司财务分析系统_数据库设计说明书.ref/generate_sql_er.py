# -*- coding: utf-8 -*-
import os
from model_metadata import (
    TABLES, DATABASE_NAME, STATEMENT_ITEMS, ROLES, SYSTEM_PARAMS,
    INDICATOR_FORMULAS,
)

OUT_DIR = r"E:/空间/数据库设计/数据库设计成果"
SQL_PATH = os.path.join(OUT_DIR, "基于AI智能体的上市公司财务分析系统_MySQL8.sql")
VALIDATION_PATH = os.path.join(OUT_DIR, "基于AI智能体的上市公司财务分析系统_校验查询.sql")
ER_PATH = os.path.join(OUT_DIR, "基于AI智能体的上市公司财务分析系统_ER图.mmd")
ER_CORE_PATH = os.path.join(OUT_DIR, "基于AI智能体的上市公司财务分析系统_ER图_财务核心.mmd")


def q(name):
    return "`" + name.replace("`", "``") + "`"


def sql_string(value):
    return "'" + str(value).replace("\\", "\\\\").replace("'", "''") + "'"


def column_def(field):
    parts = [q(field["name"]), field["type"]]
    parts.append("NULL" if field["null"] else "NOT NULL")
    if field["default"] is not None:
        parts.append("DEFAULT " + field["default"])
    elif field["null"] and not field["auto"]:
        parts.append("DEFAULT NULL")
    if field["on_update"]:
        parts.append("ON UPDATE CURRENT_TIMESTAMP")
    if field["auto"]:
        parts.append("AUTO_INCREMENT")
    parts.append("COMMENT " + sql_string(field["comment"]))
    return "  " + " ".join(parts)


def create_table_sql(table_def):
    name = table_def["name"]
    lines = [f"-- {table_def['domain']}：{table_def['description']}",
             f"DROP TABLE IF EXISTS {q(name)};",
             f"CREATE TABLE {q(name)} ("]
    definitions = [column_def(field) for field in table_def["fields"]]
    pk_fields = [field["name"] for field in table_def["fields"] if field["pk"]]
    if pk_fields:
        definitions.append("  PRIMARY KEY (" + ", ".join(q(f) for f in pk_fields) + ")")
    for key_name, columns in table_def["uniques"]:
        definitions.append(f"  UNIQUE KEY {q(key_name)} (" + ", ".join(q(c) for c in columns) + ")")

    index_specs = list(table_def["indexes"])
    covered_first = {columns[0] for _, columns in table_def["uniques"] + table_def["indexes"] if columns}
    if pk_fields:
        covered_first.add(pk_fields[0])
    for field in table_def["fields"]:
        if (field["fk"] or field["index"]) and field["name"] not in covered_first:
            index_name = f"idx_{name}_{field['name']}"
            index_specs.append((index_name, [field["name"]]))
            covered_first.add(field["name"])
    for key_name, columns in index_specs:
        definitions.append(f"  KEY {q(key_name)} (" + ", ".join(q(c) for c in columns) + ")")

    for field in table_def["fields"]:
        if field["fk"]:
            parent_table, parent_field = field["fk"].split(".")
            fk_name = f"fk_{name}_{field['name']}_{parent_table}"
            if len(fk_name) > 64:
                fk_name = fk_name[:64]
            definitions.append(
                f"  CONSTRAINT {q(fk_name)} FOREIGN KEY ({q(field['name'])}) "
                f"REFERENCES {q(parent_table)} ({q(parent_field)}) "
                f"ON DELETE {field['on_delete'] or 'RESTRICT'} ON UPDATE CASCADE"
            )
    for check_name, expression in table_def["checks"]:
        definitions.append(f"  CONSTRAINT {q(check_name)} CHECK ({expression})")

    lines.append(",\n".join(definitions))
    lines.append(f") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT={sql_string(table_def['comment'])};\n")
    return "\n".join(lines)


sql = []
sql.append("-- ============================================================================")
sql.append("-- 基于AI智能体的上市公司财务分析系统 · MySQL 8 初始化脚本")
sql.append("-- 设计日期：2026-11-25")
sql.append("-- 依据：需求定义书、PRD V1.3、模板.xls、ticketServer.sql及三大财务报表")
sql.append("-- 警告：本脚本会删除当前数据库中的同名表。执行前请备份并确认目标数据库。")
sql.append("-- 字符集：utf8mb4；存储引擎：InnoDB；金额空白保持NULL，不以0代替。")
sql.append("-- ============================================================================\n")
sql.append("SET NAMES utf8mb4;")
sql.append("SET time_zone = '+08:00';")
sql.append(f"CREATE DATABASE IF NOT EXISTS {q(DATABASE_NAME)} DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;")
sql.append(f"USE {q(DATABASE_NAME)};\n")
sql.append("SET FOREIGN_KEY_CHECKS = 0;")
for table_def in reversed(TABLES):
    sql.append(f"DROP TABLE IF EXISTS {q(table_def['name'])};")
sql.append("DROP VIEW IF EXISTS `v_financial_indicator_trend`;")
sql.append("DROP VIEW IF EXISTS `v_company_data_completeness`;")
sql.append("DROP VIEW IF EXISTS `v_report_item_detail`;")
sql.append("SET FOREIGN_KEY_CHECKS = 1;\n")
for table_def in TABLES:
    sql.append(create_table_sql(table_def))

# Base roles
sql.append("-- ----------------------------------------------------------------------------")
sql.append("-- 基础角色")
sql.append("-- ----------------------------------------------------------------------------")
sql.append("INSERT INTO `sys_role` (`role_code`, `role_name`, `description`, `status`) VALUES")
sql.append(",\n".join(f"  ({sql_string(code)}, {sql_string(name)}, {sql_string(desc)}, 1)" for code, name, desc in ROLES) + ";\n")

# System parameters
sql.append("-- ----------------------------------------------------------------------------")
sql.append("-- 系统参数：页面年度范围与物理存储范围分离；评分权重合计1.00")
sql.append("-- ----------------------------------------------------------------------------")
sql.append("INSERT INTO `sys_param` (`param_key`, `param_name`, `param_value`, `param_type`, `value_min`, `value_max`, `description`) VALUES")
param_rows = []
for key, name, value, type_, min_, max_, desc in SYSTEM_PARAMS:
    param_rows.append(
        f"  ({sql_string(key)}, {sql_string(name)}, {sql_string(value)}, {sql_string(type_)}, "
        f"{min_ if min_ is not None else 'NULL'}, {max_ if max_ is not None else 'NULL'}, {sql_string(desc)})"
    )
sql.append(",\n".join(param_rows) + ";\n")

# Indicator definitions as maintainable dictionary entries
sql.append("-- ----------------------------------------------------------------------------")
sql.append("-- 指标字典：公式中的NULLIF用于零分母保护；无来源数据时结果保持NULL")
sql.append("-- ----------------------------------------------------------------------------")
sql.append("INSERT INTO `sys_dict` (`dict_type`, `item_code`, `item_name`, `sort_no`, `status`, `remark`) VALUES")
indicator_rows = []
for order, (code, name, formula, unit) in enumerate(INDICATOR_FORMULAS, start=1):
    indicator_rows.append(f"  ('INDICATOR', {sql_string(code)}, {sql_string(name)}, {order}, 1, {sql_string('公式：' + formula + '；单位：' + unit)})")
validation_rules = [
    ("BS_BALANCE", "资产总计=负债和所有者权益总计", "ERROR"),
    ("CF_NET_INCREASE", "现金及现金等价物净增加额=经营+投资+筹资+汇率影响", "ERROR"),
    ("CF_ENDING_CASH", "期末现金及现金等价物余额=净增加额+期初余额", "ERROR"),
    ("CF_SUPPLEMENT", "补充资料经营活动产生现金流量净额≈主表经营活动产生的现金流量净额", "WARNING"),
    ("BS_CF_CASH", "期末现金及现金等价物余额≈货币资金；附注差异仅预警", "WARNING"),
    ("IS_CF_NET_PROFIT", "现金流量表补充资料净利润≈利润表净利润", "WARNING"),
    ("PERIOD_BASIS", "利润表和现金流量表按累计口径使用，不与资产负债时点值混用", "WARNING"),
]
for order, (code, name, level) in enumerate(validation_rules, start=1):
    indicator_rows.append(f"  ('VALIDATION_RULE', {sql_string(code)}, {sql_string(name)}, {order}, 1, {sql_string('校验级别：' + level + '；差异只记录，不自动调整源数据')})")
sql.append(",\n".join(indicator_rows) + ";\n")

# Full statement line item dictionary from the three supplied workbooks
sql.append("-- ----------------------------------------------------------------------------")
sql.append("-- 三大报表标准行项目：BS 114行、IS 49行、CF 91行（含空标题行）")
sql.append("-- source_row_no保留源模板行号；is_section=1表示空标题行，金额应为NULL")
sql.append("-- ----------------------------------------------------------------------------")
sql.append("INSERT INTO `statement_item_def` (`statement_type`, `item_code`, `item_name`, `parent_code`, `item_level`, `section_name`, `source_row_no`, `display_order`, `default_unit`, `value_semantics`, `is_section`, `is_total`, `status`) VALUES")
item_rows = []
for item in STATEMENT_ITEMS:
    item_rows.append(
        "  (" + ", ".join([
            sql_string(item["statement_type"]), sql_string(item["item_code"]), sql_string(item["item_name"]),
            sql_string(item["parent_code"]) if item["parent_code"] else "NULL", str(item["item_level"]),
            sql_string(item["section_name"]), str(item["source_row_no"]), str(item["display_order"]),
            sql_string(item["default_unit"]), sql_string(item["value_semantics"]),
            str(item["is_section"]), str(item["is_total"]), str(item["status"]),
        ]) + ")"
    )
sql.append(",\n".join(item_rows) + ";\n")

# Views
sql.append("-- ----------------------------------------------------------------------------")
sql.append("-- 查询视图：报表明细追溯、公司年度完整度、指标趋势")
sql.append("-- ----------------------------------------------------------------------------")
sql.append(r"""CREATE VIEW `v_report_item_detail` AS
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
""")
sql.append(r"""CREATE VIEW `v_company_data_completeness` AS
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
""")
sql.append(r"""CREATE VIEW `v_financial_indicator_trend` AS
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
""")
sql.append("-- 初始化完成。业务报表金额由导入程序写入，不在本脚本中虚构样例数据。")

with open(SQL_PATH, "w", encoding="utf-8", newline="\n") as file:
    file.write("\n".join(sql))

# Validation queries use the same standard item codes as the seed dictionary.
validation_sql = r"""-- ============================================================================
-- 财务分析系统 · 数据质量与一致性校验查询（MySQL 8）
-- ERROR规则应阻止正式归档；WARNING规则只提示并写入report_validation。
-- ============================================================================
USE `financial_analysis`;

-- 1. 正式报告唯一性：应返回0行。
SELECT `company_id`, `statement_type`, `report_date`, `report_scope`, COUNT(*) AS `duplicate_count`
FROM `financial_report`
WHERE `data_status` = 1
GROUP BY `company_id`, `statement_type`, `report_date`, `report_scope`
HAVING COUNT(*) > 1;

-- 2. 来源空值不得被误写为0：仅用于抽查，不代表所有0都异常。
SELECT `report_id`, `item_code`, `item_name`, `amount`, `source_row_no`, `source_column_no`, `quality_status`
FROM `report_item`
WHERE `quality_status` = 'EMPTY' AND `amount` IS NOT NULL;

-- 3. ERROR：资产总计 = 负债和所有者权益总计。
SELECT r.`report_id`, r.`company_id`, r.`report_date`,
       MAX(CASE WHEN i.`item_code` = 'BS_054' THEN i.`amount` END) AS `assets_total`,
       MAX(CASE WHEN i.`item_code` = 'BS_114' THEN i.`amount` END) AS `liabilities_equity_total`,
       MAX(CASE WHEN i.`item_code` = 'BS_054' THEN i.`amount` END) -
       MAX(CASE WHEN i.`item_code` = 'BS_114' THEN i.`amount` END) AS `difference_amount`
FROM `financial_report` r
JOIN `report_item` i ON i.`report_id` = r.`report_id`
WHERE r.`statement_type` = 'BS' AND i.`item_code` IN ('BS_054', 'BS_114')
GROUP BY r.`report_id`, r.`company_id`, r.`report_date`
HAVING `difference_amount` IS NOT NULL AND ABS(`difference_amount`) > 0.01;

-- 4. ERROR：现金净增加额 = 经营 + 投资 + 筹资 + 汇率影响。
SELECT r.`report_id`, r.`company_id`, r.`report_date`,
       MAX(CASE WHEN i.`item_code` = 'CF_055' THEN i.`amount` END) AS `net_increase`,
       COALESCE(MAX(CASE WHEN i.`item_code` = 'CF_026' THEN i.`amount` END), 0) +
       COALESCE(MAX(CASE WHEN i.`item_code` = 'CF_040' THEN i.`amount` END), 0) +
       COALESCE(MAX(CASE WHEN i.`item_code` = 'CF_053' THEN i.`amount` END), 0) +
       COALESCE(MAX(CASE WHEN i.`item_code` = 'CF_054' THEN i.`amount` END), 0) AS `calculated_increase`
FROM `financial_report` r
JOIN `report_item` i ON i.`report_id` = r.`report_id`
WHERE r.`statement_type` = 'CF' AND i.`item_code` IN ('CF_026','CF_040','CF_053','CF_054','CF_055')
GROUP BY r.`report_id`, r.`company_id`, r.`report_date`
HAVING `net_increase` IS NOT NULL AND ABS(`net_increase` - `calculated_increase`) > 0.01;

-- 5. ERROR：期末现金及现金等价物 = 净增加额 + 期初余额。
SELECT r.`report_id`, r.`company_id`, r.`report_date`,
       MAX(CASE WHEN i.`item_code` = 'CF_057' THEN i.`amount` END) AS `ending_cash`,
       MAX(CASE WHEN i.`item_code` = 'CF_055' THEN i.`amount` END) +
       MAX(CASE WHEN i.`item_code` = 'CF_056' THEN i.`amount` END) AS `calculated_ending_cash`
FROM `financial_report` r
JOIN `report_item` i ON i.`report_id` = r.`report_id`
WHERE r.`statement_type` = 'CF' AND i.`item_code` IN ('CF_055','CF_056','CF_057')
GROUP BY r.`report_id`, r.`company_id`, r.`report_date`
HAVING `ending_cash` IS NOT NULL AND ABS(`ending_cash` - `calculated_ending_cash`) > 0.01;

-- 6. WARNING：补充资料经营净额与主表经营净额差异。
SELECT r.`report_id`, r.`company_id`, r.`report_date`,
       MAX(CASE WHEN i.`item_code` = 'CF_026' THEN i.`amount` END) AS `main_operating_cf`,
       MAX(CASE WHEN i.`item_code` = 'CF_083' THEN i.`amount` END) AS `supplement_operating_cf`,
       MAX(CASE WHEN i.`item_code` = 'CF_083' THEN i.`amount` END) -
       MAX(CASE WHEN i.`item_code` = 'CF_026' THEN i.`amount` END) AS `difference_amount`
FROM `financial_report` r
JOIN `report_item` i ON i.`report_id` = r.`report_id`
WHERE r.`statement_type` = 'CF' AND i.`item_code` IN ('CF_026','CF_083')
GROUP BY r.`report_id`, r.`company_id`, r.`report_date`
HAVING `difference_amount` IS NOT NULL AND ABS(`difference_amount`) > 0.01;

-- 7. WARNING：资产负债货币资金与现金及现金等价物差异，需结合附注判断。
SELECT bs.`company_id`, bs.`report_date`,
       bsi.`amount` AS `monetary_funds`, cfi.`amount` AS `ending_cash_equivalents`,
       bsi.`amount` - cfi.`amount` AS `difference_amount`
FROM `financial_report` bs
JOIN `report_item` bsi ON bsi.`report_id` = bs.`report_id` AND bsi.`item_code` = 'BS_002'
JOIN `financial_report` cf ON cf.`company_id` = bs.`company_id` AND cf.`report_date` = bs.`report_date`
                          AND cf.`statement_type` = 'CF' AND cf.`report_scope` = bs.`report_scope`
JOIN `report_item` cfi ON cfi.`report_id` = cf.`report_id` AND cfi.`item_code` = 'CF_057'
WHERE bs.`statement_type` = 'BS' AND bsi.`amount` IS NOT NULL AND cfi.`amount` IS NOT NULL
  AND ABS(bsi.`amount` - cfi.`amount`) > 0.01;

-- 8. WARNING：利润表净利润与现金流量表补充资料净利润差异。
SELECT ist.`company_id`, ist.`report_date`,
       isi.`amount` AS `income_statement_net_profit`, cfi.`amount` AS `supplement_net_profit`,
       isi.`amount` - cfi.`amount` AS `difference_amount`
FROM `financial_report` ist
JOIN `report_item` isi ON isi.`report_id` = ist.`report_id` AND isi.`item_code` = 'IS_040'
JOIN `financial_report` cf ON cf.`company_id` = ist.`company_id` AND cf.`report_date` = ist.`report_date`
                          AND cf.`statement_type` = 'CF' AND cf.`report_scope` = ist.`report_scope`
JOIN `report_item` cfi ON cfi.`report_id` = cf.`report_id` AND cfi.`item_code` = 'CF_059'
WHERE ist.`statement_type` = 'IS' AND isi.`amount` IS NOT NULL AND cfi.`amount` IS NOT NULL
  AND ABS(isi.`amount` - cfi.`amount`) > 0.01;

-- 9. 公司年度三大报表完整度。
SELECT * FROM `v_company_data_completeness` ORDER BY `stock_code`;

-- 10. 指标趋势及零分母空值检查。
SELECT * FROM `v_financial_indicator_trend`
WHERE `indicator_code` IN ('GROSS_MARGIN','NET_MARGIN','ROE','DEBT_RATIO')
ORDER BY `company_id`, `indicator_code`, `report_type`, `report_date`;
"""
with open(VALIDATION_PATH, "w", encoding="utf-8", newline="\n") as file:
    file.write(validation_sql)

ER_BUSINESS_FIELDS = {
    "stock_code", "company_name", "username", "role_code", "report_date", "report_year",
    "report_type", "statement_type", "report_scope", "value_basis", "data_status",
    "item_code", "item_name", "amount", "unit", "source_row_no", "source_column_no",
    "indicator_code", "indicator_name", "indicator_value", "status", "alert_status",
    "task_no", "task_type", "title", "message_role", "content", "notification_type",
    "is_read", "param_key", "param_value", "batch_no", "plan_name", "view_name",
}


def mermaid_type(type_string):
    return type_string.split("(", 1)[0]


def build_mermaid(table_defs):
    included = {t["name"] for t in table_defs}
    lines = [
        '%%{init: {"theme":"base","themeVariables":{"primaryColor":"#DCE6F1","primaryTextColor":"#1F2937","primaryBorderColor":"#1F4E79","lineColor":"#2E7D5B","fontFamily":"Microsoft YaHei, Arial","fontSize":"14px"},"er":{"diagramPadding":30}}}%%',
        "erDiagram",
    ]
    for table_def in table_defs:
        lines.append(f"  {table_def['name']} {{")
        for field in table_def["fields"]:
            if not (field["pk"] or field["fk"] or field["name"] in ER_BUSINESS_FIELDS):
                continue
            keys = []
            if field["pk"]:
                keys.append("PK")
            if field["fk"]:
                keys.append("FK")
            if any(field["name"] in cols and len(cols) == 1 for _, cols in table_def["uniques"]):
                keys.append("UK")
            key_text = (" " + ", ".join(keys)) if keys else ""
            comment = field["comment"].replace('"', "'")
            lines.append(f"    {mermaid_type(field['type'])} {field['name']}{key_text} \"{comment}\"")
        lines.append("  }")
    for child in table_defs:
        for field in child["fields"]:
            if not field["fk"]:
                continue
            parent = field["fk"].split(".")[0]
            if parent in included:
                lines.append(f"  {parent} ||--o{{ {child['name']} : \"{field['name']}\"")
    return "\n".join(lines) + "\n"


with open(ER_PATH, "w", encoding="utf-8", newline="\n") as file:
    file.write(build_mermaid(TABLES))

core_names = {
    "sys_user", "company_info", "company_year_scope", "import_batch", "financial_report",
    "import_error", "report_validation", "statement_item_def", "report_item",
    "financial_indicator", "indicator_alert", "sys_param",
}
with open(ER_CORE_PATH, "w", encoding="utf-8", newline="\n") as file:
    file.write(build_mermaid([t for t in TABLES if t["name"] in core_names]))

print(f"sql={SQL_PATH}")
print(f"validation={VALIDATION_PATH}")
print(f"er={ER_PATH}")
print(f"er_core={ER_CORE_PATH}")
print(f"tables={len(TABLES)} statement_items={len(STATEMENT_ITEMS)}")
