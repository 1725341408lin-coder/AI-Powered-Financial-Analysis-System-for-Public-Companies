# -*- coding: utf-8 -*-
import os
import re
from collections import Counter
from openpyxl import load_workbook
from model_metadata import TABLES, STATEMENT_ITEMS

OUT = r"E:/空间/数据库设计/数据库设计成果"
SQL = os.path.join(OUT, "基于AI智能体的上市公司财务分析系统_MySQL8.sql")
XLSX = os.path.join(OUT, "基于AI智能体的上市公司财务分析系统_数据库设计说明书.xlsx")
ER = os.path.join(OUT, "基于AI智能体的上市公司财务分析系统_ER图.mmd")

errors = []
notes = []
table_map = {t["name"]: t for t in TABLES}
field_map = {(t["name"], f["name"]): f for t in TABLES for f in t["fields"]}

if len(TABLES) != 29:
    errors.append(f"Expected 29 tables, got {len(TABLES)}")
if len({t['name'] for t in TABLES}) != len(TABLES):
    errors.append("Duplicate table names")

# Referential integrity and identifier checks
constraint_names = []
for table_def in TABLES:
    t = table_def["name"]
    for key_name, _ in table_def["uniques"] + table_def["indexes"]:
        constraint_names.append(key_name)
    for check_name, _ in table_def["checks"]:
        constraint_names.append(check_name)
    for field in table_def["fields"]:
        if field["fk"]:
            parent_table, parent_field = field["fk"].split(".")
            if (parent_table, parent_field) not in field_map:
                errors.append(f"Broken FK {t}.{field['name']} -> {field['fk']}")
            if TABLES.index(table_map[parent_table]) > TABLES.index(table_def):
                errors.append(f"Parent table created after child: {t} -> {parent_table}")
            constraint_names.append(f"fk_{t}_{field['name']}_{parent_table}"[:64])
        if field["name"] == "amount" and field["default"] is not None:
            errors.append("report_item.amount must not default to zero or another value")
for name in constraint_names:
    if len(name) > 64:
        errors.append(f"Identifier exceeds 64 chars: {name}")
for name, count in Counter(constraint_names).items():
    if count > 1 and not name.startswith("idx_"):
        errors.append(f"Duplicate constraint name: {name}")

# Seed dictionary checks
codes = [(i["statement_type"], i["item_code"]) for i in STATEMENT_ITEMS]
if len(codes) != len(set(codes)):
    errors.append("Duplicate statement item codes")
counts = Counter(i["statement_type"] for i in STATEMENT_ITEMS)
expected_counts = {"BS": 114, "IS": 49, "CF": 91}
if dict(counts) != expected_counts:
    errors.append(f"Unexpected statement item counts: {dict(counts)}")
for item in STATEMENT_ITEMS:
    if item["item_code"] in {"IS_044", "IS_045"}:
        if item["default_unit"] != "元/股" or item["value_semantics"] != "PER_SHARE":
            errors.append(f"EPS unit mismatch: {item['item_code']}")
    elif item["default_unit"] != "元":
        errors.append(f"Amount unit mismatch: {item['item_code']}")

# SQL structure and cross-artifact field checks
with open(SQL, encoding="utf-8") as file:
    sql = file.read()
create_tables = re.findall(r"CREATE TABLE `([^`]+)`", sql)
if create_tables != [t["name"] for t in TABLES]:
    errors.append("SQL CREATE TABLE order/list differs from metadata")
for t in TABLES:
    block_match = re.search(r"CREATE TABLE `" + re.escape(t["name"]) + r"` \((.*?)\) ENGINE=", sql, re.S)
    if not block_match:
        errors.append(f"Missing SQL table block: {t['name']}")
        continue
    block = block_match.group(1)
    for field in t["fields"]:
        if f"`{field['name']}`" not in block:
            errors.append(f"Missing SQL field: {t['name']}.{field['name']}")
for view in ["v_report_item_detail", "v_company_data_completeness", "v_financial_indicator_trend"]:
    if f"CREATE VIEW `{view}`" not in sql:
        errors.append(f"Missing view: {view}")
if sql.count("INSERT INTO `statement_item_def`") != 1:
    errors.append("Statement item seed block missing")

# Workbook layout and field dictionary checks
wb = load_workbook(XLSX, read_only=False, data_only=False)
expected_sheets = ["表清单", "关系清单", "Sheet1"] + [t["name"] for t in TABLES]
if wb.sheetnames != expected_sheets:
    errors.append("Workbook sheet list/order mismatch")
expected_headers = ["序号", "中文名称", "英文名称", "是否为空", "类型", "大小", "精度", "小数", "默认", "主键", "候选键", "外键", "索引", "检验规则", "注释"]
for t in TABLES:
    ws = wb[t["name"]]
    headers = [ws.cell(5, c).value for c in range(2, 17)]
    if headers != expected_headers:
        errors.append(f"Template headers mismatch: {t['name']}")
    if ws["B2"].value != "数据库设计说明书" or ws["E4"].value != t["name"]:
        errors.append(f"Template title/name mismatch: {t['name']}")
    for offset, field in enumerate(t["fields"], start=6):
        if ws.cell(offset, 4).value != field["name"]:
            errors.append(f"Workbook field mismatch: {t['name']} row {offset}")
    if ws.cell(6 + len(t["fields"]), 2).value != "END":
        errors.append(f"Missing END marker: {t['name']}")

# ER source includes every entity and every FK relationship
with open(ER, encoding="utf-8") as file:
    er = file.read()
for t in TABLES:
    if not re.search(r"^  " + re.escape(t["name"]) + r" \{$", er, re.M):
        errors.append(f"ER entity missing: {t['name']}")
for child in TABLES:
    for field in child["fields"]:
        if field["fk"]:
            parent = field["fk"].split(".")[0]
            relation = f"{parent} ||--o{{ {child['name']} : \"{field['name']}\""
            if relation not in er:
                errors.append(f"ER relationship missing: {relation}")

# Output presence and basic file sizes
for filename in [
    "基于AI智能体的上市公司财务分析系统_数据库设计说明书.xlsx",
    "基于AI智能体的上市公司财务分析系统_MySQL8.sql",
    "基于AI智能体的上市公司财务分析系统_校验查询.sql",
    "基于AI智能体的上市公司财务分析系统_ER图.mmd",
    "基于AI智能体的上市公司财务分析系统_ER图.svg",
    "基于AI智能体的上市公司财务分析系统_ER图.png",
    "基于AI智能体的上市公司财务分析系统_ER图_财务核心.svg",
    "基于AI智能体的上市公司财务分析系统_ER图_财务核心.png",
]:
    path = os.path.join(OUT, filename)
    if not os.path.exists(path) or os.path.getsize(path) < 100:
        errors.append(f"Missing or empty output: {filename}")
    else:
        notes.append(f"{filename}: {os.path.getsize(path):,} bytes")

print(f"tables={len(TABLES)} fields={sum(len(t['fields']) for t in TABLES)} relationships={sum(1 for t in TABLES for f in t['fields'] if f['fk'])}")
print(f"statement_items={dict(counts)} total={len(STATEMENT_ITEMS)}")
print(f"workbook_sheets={len(wb.sheetnames)}")
for note in notes:
    print(note)
if errors:
    print("VALIDATION FAILED")
    for error in errors:
        print("ERROR:", error)
    raise SystemExit(1)
print("VALIDATION PASSED: metadata, workbook, SQL and ER are consistent.")
