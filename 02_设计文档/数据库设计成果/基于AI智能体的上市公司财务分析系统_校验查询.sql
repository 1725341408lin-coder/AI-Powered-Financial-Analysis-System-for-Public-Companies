-- ============================================================================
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
