# -*- coding: utf-8 -*-
import os
import re
from datetime import datetime

try:
    import openpyxl
    from openpyxl import Workbook
    from openpyxl.styles import Font, PatternFill, Border, Side, Alignment
    from openpyxl.utils import get_column_letter
except ImportError:
    import subprocess
    import sys
    subprocess.check_call([sys.executable, "-m", "pip", "install", "--quiet", "openpyxl>=3.1.0"])
    from openpyxl import Workbook
    from openpyxl.styles import Font, PatternFill, Border, Side, Alignment
    from openpyxl.utils import get_column_letter

from model_metadata import TABLES, DESIGN_DATE, INDICATOR_FORMULAS

OUTPUT_DIR = r"E:/空间/数据库设计/数据库设计成果"
TITLE = "基于AI智能体的上市公司财务分析系统_数据库设计说明书"
OUTPUT_XLSX = os.path.join(OUTPUT_DIR, TITLE + ".xlsx")
if os.path.exists(OUTPUT_XLSX):
    stamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    OUTPUT_XLSX = os.path.join(OUTPUT_DIR, TITLE + "_" + stamp + ".xlsx")


def xl_color(css_hex: str) -> str:
    value = css_hex.removeprefix("#").upper()
    if len(value) != 6:
        raise ValueError(f"Expected #RRGGBB, got: {css_hex}")
    return "FF" + value


XL_PRIMARY = xl_color("#1F4E79")
XL_PRIMARY_LIGHT = xl_color("#DCE6F1")
XL_SECONDARY = xl_color("#2E7D5B")
XL_HEADER_TEXT = xl_color("#FFFFFF")
XL_TEXT = xl_color("#1F2937")
XL_MUTED = xl_color("#5B6573")
XL_GRID = xl_color("#9AA7B4")
XL_LIGHT = xl_color("#F5F7FA")
XL_INPUT = xl_color("#EDF2F7")
XL_WHITE = xl_color("#FFFFFF")
XL_WARNING = xl_color("#FFF2CC")

thin_side = Side(style="thin", color=XL_GRID)
medium_side = Side(style="medium", color=XL_PRIMARY)
THIN_BORDER = Border(left=thin_side, right=thin_side, top=thin_side, bottom=thin_side)
HEADER_BORDER = Border(left=thin_side, right=thin_side, top=medium_side, bottom=medium_side)

DOMAIN_COLORS = {
    "系统与权限": xl_color("#4472C4"),
    "公司档案": xl_color("#2E7D5B"),
    "报告与导入": xl_color("#1F4E79"),
    "指标与预警": xl_color("#C0392B"),
    "分析与对话": xl_color("#8064A2"),
    "消息与通知": xl_color("#BF9000"),
}

wb = Workbook()
wb.remove(wb.active)
wb.properties.title = TITLE
wb.properties.subject = "MySQL 8数据库逻辑模型、物理模型、字段字典与表关系"
wb.properties.creator = "WorkBuddy"
wb.properties.keywords = "数据库设计,ER图,MySQL 8,财务分析"
wb.properties.description = "依据需求定义书、PRD、模板、参考SQL及鞍钢股份三大财务报表设计。"


def set_all_font(ws, cell_range, name="宋体", size=10, bold=False, color=XL_TEXT):
    for row in ws[cell_range]:
        for cell in row:
            cell.font = Font(name=name, size=size, bold=bold, color=color)


def style_merged_row(ws, row, start_col, end_col, value, fill=None, font=None, alignment=None, height=None):
    ws.merge_cells(start_row=row, start_column=start_col, end_row=row, end_column=end_col)
    cell = ws.cell(row=row, column=start_col, value=value)
    for col in range(start_col, end_col + 1):
        c = ws.cell(row=row, column=col)
        c.border = THIN_BORDER
        if fill:
            c.fill = fill
    if font:
        cell.font = font
    if alignment:
        cell.alignment = alignment
    if height:
        ws.row_dimensions[row].height = height
    return cell


def parse_sql_type(type_string):
    match = re.fullmatch(r"([A-Z]+)(?:\((\d+)(?:,(\d+))?\))?", type_string)
    if not match:
        return type_string, "", "", ""
    base, first, scale = match.groups()
    if base in {"DECIMAL", "NUMERIC"}:
        return base, "", first or "", scale or ""
    return base, first or "", "", ""


def unique_labels(table_def, field_name):
    labels = []
    for name, columns in table_def["uniques"]:
        if field_name in columns:
            labels.append(name if len(columns) > 1 else "UNIQUE")
    return "; ".join(labels)


def check_labels(table_def, field_name):
    pattern = re.compile(r"\b" + re.escape(field_name) + r"\b")
    return "; ".join(expr for _, expr in table_def["checks"] if pattern.search(expr))


def index_label(table_def, field_name):
    if any(field_name in columns for _, columns in table_def["indexes"]):
        return "Y"
    if any(field_name in columns for _, columns in table_def["uniques"]):
        return "Y"
    field = next(f for f in table_def["fields"] if f["name"] == field_name)
    return "Y" if field["index"] or field["fk"] else ""


def setup_sheet_view(ws, landscape=True):
    ws.sheet_view.showGridLines = False
    ws.sheet_view.zoomScale = 85
    ws.page_setup.orientation = "landscape" if landscape else "portrait"
    ws.page_setup.paperSize = ws.PAPERSIZE_A4
    ws.page_setup.fitToWidth = 1
    ws.page_setup.fitToHeight = 0
    ws.sheet_properties.pageSetUpPr.fitToPage = True
    ws.page_margins.left = 0.25
    ws.page_margins.right = 0.25
    ws.page_margins.top = 0.4
    ws.page_margins.bottom = 0.4


# 1. Table catalog and key design decisions
ws = wb.create_sheet("表清单")
ws.sheet_properties.tabColor = XL_PRIMARY
setup_sheet_view(ws)
widths = {"A": 3, "B": 8, "C": 16, "D": 28, "E": 26, "F": 12, "G": 24, "H": 58}
for col, width in widths.items():
    ws.column_dimensions[col].width = width
style_merged_row(ws, 2, 2, 8, "数据库设计说明书 · 数据表清单", PatternFill("solid", fgColor=XL_PRIMARY),
                 Font(name="黑体", size=18, bold=True, color=XL_HEADER_TEXT),
                 Alignment(horizontal="center", vertical="center"), 34)
style_merged_row(ws, 3, 2, 8, "依据：需求定义书 V1.4、PRD V1.3、模板.xls、ticketServer.sql、鞍钢股份三大财务报表｜数据库：MySQL 8 / utf8mb4",
                 PatternFill("solid", fgColor=XL_PRIMARY_LIGHT), Font(name="宋体", size=10, color=XL_TEXT),
                 Alignment(horizontal="left", vertical="center"), 26)
headers = ["序号", "业务域", "表英文名", "表中文名", "字段数", "主键", "表说明"]
for idx, header in enumerate(headers, start=2):
    cell = ws.cell(row=5, column=idx, value=header)
    cell.fill = PatternFill("solid", fgColor=XL_PRIMARY)
    cell.font = Font(name="黑体", size=10, bold=True, color=XL_HEADER_TEXT)
    cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
    cell.border = HEADER_BORDER
catalog_start = 6
for offset, table_def in enumerate(TABLES):
    row = catalog_start + offset
    pk_names = ", ".join(f["name"] for f in table_def["fields"] if f["pk"])
    values = [offset + 1, table_def["domain"], table_def["name"], table_def["comment"], len(table_def["fields"]), pk_names, table_def["description"]]
    for col, value in enumerate(values, start=2):
        cell = ws.cell(row=row, column=col, value=value)
        cell.border = THIN_BORDER
        cell.alignment = Alignment(horizontal="center" if col in {2, 3, 6, 7} else "left", vertical="center", wrap_text=True)
        cell.font = Font(name="宋体", size=10, color=XL_TEXT)
        if offset % 2 == 1:
            cell.fill = PatternFill("solid", fgColor=XL_LIGHT)
    link_cell = ws.cell(row=row, column=4)
    link_cell.hyperlink = f"#'{table_def['name']}'!B2"
    link_cell.font = Font(name="Times New Roman", size=10, color=XL_PRIMARY, underline="single")

catalog_end = catalog_start + len(TABLES) - 1
ws.auto_filter.ref = f"B5:H{catalog_end}"
ws.freeze_panes = "B6"

notes_title = catalog_end + 3
style_merged_row(ws, notes_title, 2, 8, "关键设计决策", PatternFill("solid", fgColor=XL_PRIMARY),
                 Font(name="黑体", size=12, bold=True, color=XL_HEADER_TEXT),
                 Alignment(horizontal="left", vertical="center"), 26)
notes = [
    ("报表统一建模", "资产负债表、利润表、现金流量表共用 financial_report + report_item 长表模型；科目定义与期间事实分离。"),
    ("期间与口径", "支持Q1/H1/Q3/ANNUAL；资产负债表为POINT时点值，利润表和现金流量表为CUMULATIVE累计值；保留UNKNOWN/CONSOLIDATED/PARENT口径。"),
    ("空值与单位", "源表空白保持NULL，不转换为0；金额单位为元，基本/稀释每股收益单位为元/股。"),
    ("来源可追溯", "report_item保存源行号、源列号、来源文件及质量状态；chat_source结构化保存AI回答引用。"),
    ("质量校验", "report_validation区分ERROR强校验与WARNING预警；不等式、附注差异和货币资金差异只记录，不自动调数。"),
    ("年度范围", "页面当前按2005—2027控制；物理模型支持1900—2100，以兼容源表1994—2026的历史期间。"),
    ("密码安全", "将SRS中的明文密码字段修正为password_hash，使用BCrypt等加盐哈希；连续失败次数只审计，不锁定。"),
    ("规范化", "分析方案指标使用analysis_plan_indicator关联表，不保存逗号分隔ID；用户关注公司和对比公司同样采用关联表。"),
    ("删除策略", "已有报告的公司不允许物理删除；外键默认RESTRICT，仅用户自有偏好、会话等从属数据按需CASCADE。"),
    ("指标一致性", "financial_indicator统一保存公式、版本和期间值，看板、总体分析和AI问答必须同源；分母为0时结果为NULL。"),
]
for i, (topic, detail) in enumerate(notes, start=notes_title + 1):
    ws.merge_cells(start_row=i, start_column=3, end_row=i, end_column=8)
    ws.cell(row=i, column=2, value=topic)
    ws.cell(row=i, column=3, value=detail)
    for col in range(2, 9):
        cell = ws.cell(row=i, column=col)
        cell.border = THIN_BORDER
        cell.fill = PatternFill("solid", fgColor=XL_LIGHT if i % 2 else XL_WHITE)
        cell.alignment = Alignment(horizontal="left", vertical="top", wrap_text=True)
        cell.font = Font(name="宋体", size=10, bold=(col == 2), color=XL_TEXT)

formula_title = notes_title + len(notes) + 2
style_merged_row(ws, formula_title, 2, 8, "核心指标统一口径（计算时保留空值并保护零分母）", PatternFill("solid", fgColor=XL_PRIMARY),
                 Font(name="黑体", size=12, bold=True, color=XL_HEADER_TEXT),
                 Alignment(horizontal="left", vertical="center"), 26)
for col, header in enumerate(["指标编码", "指标名称", "计算公式", "单位"], start=2):
    target_col = col if col < 5 else 8
    if col == 4:
        ws.merge_cells(start_row=formula_title + 1, start_column=4, end_row=formula_title + 1, end_column=7)
    cell = ws.cell(row=formula_title + 1, column=target_col, value=header)
    cell.fill = PatternFill("solid", fgColor=XL_PRIMARY_LIGHT)
    cell.font = Font(name="黑体", size=10, bold=True, color=XL_TEXT)
    cell.alignment = Alignment(horizontal="center", vertical="center")
for col in range(2, 9):
    ws.cell(row=formula_title + 1, column=col).border = THIN_BORDER
for i, (code, name, formula, unit) in enumerate(INDICATOR_FORMULAS, start=formula_title + 2):
    ws.merge_cells(start_row=i, start_column=4, end_row=i, end_column=7)
    for col, value in [(2, code), (3, name), (4, formula), (8, unit)]:
        cell = ws.cell(row=i, column=col, value=value)
        cell.alignment = Alignment(horizontal="left", vertical="top", wrap_text=True)
        cell.font = Font(name="Times New Roman" if col in {2, 4} else "宋体", size=10, color=XL_TEXT)
    for col in range(2, 9):
        ws.cell(row=i, column=col).border = THIN_BORDER
ws.print_area = f"B2:H{formula_title + 1 + len(INDICATOR_FORMULAS)}"
ws.print_title_rows = "1:5"


# 2. Relationship catalog generated from the same metadata as SQL and ER
ws = wb.create_sheet("关系清单")
ws.sheet_properties.tabColor = XL_SECONDARY
setup_sheet_view(ws)
for col, width in {"A": 3, "B": 8, "C": 30, "D": 24, "E": 30, "F": 24, "G": 12, "H": 16, "I": 42}.items():
    ws.column_dimensions[col].width = width
style_merged_row(ws, 2, 2, 9, "数据库表关系清单", PatternFill("solid", fgColor=XL_PRIMARY),
                 Font(name="黑体", size=18, bold=True, color=XL_HEADER_TEXT),
                 Alignment(horizontal="center", vertical="center"), 34)
rel_headers = ["序号", "子表", "外键字段", "父表", "父表字段", "基数", "删除规则", "关系说明"]
for col, header in enumerate(rel_headers, start=2):
    cell = ws.cell(row=4, column=col, value=header)
    cell.fill = PatternFill("solid", fgColor=XL_PRIMARY)
    cell.font = Font(name="黑体", size=10, bold=True, color=XL_HEADER_TEXT)
    cell.alignment = Alignment(horizontal="center", vertical="center")
    cell.border = HEADER_BORDER
relationships = []
for child in TABLES:
    for field in child["fields"]:
        if field["fk"]:
            parent_table, parent_field = field["fk"].split(".")
            relationships.append((child["name"], field["name"], parent_table, parent_field, "1:N", field["on_delete"] or "RESTRICT", field["comment"]))
for i, rel in enumerate(relationships, start=5):
    values = [i - 4] + list(rel)
    for col, value in enumerate(values, start=2):
        cell = ws.cell(row=i, column=col, value=value)
        cell.border = THIN_BORDER
        cell.alignment = Alignment(horizontal="center" if col in {2, 7, 8} else "left", vertical="center", wrap_text=True)
        cell.font = Font(name="Times New Roman" if col in {3, 4, 5, 6} else "宋体", size=10, color=XL_TEXT)
        if i % 2 == 0:
            cell.fill = PatternFill("solid", fgColor=XL_LIGHT)
rel_end = 4 + len(relationships)
ws.auto_filter.ref = f"B4:I{rel_end}"
ws.freeze_panes = "B5"
ws.print_title_rows = "1:4"
ws.print_area = f"B2:I{rel_end}"


# 3. Design principles in the exact cells used by the supplied template
ws = wb.create_sheet("Sheet1")
ws.sheet_properties.tabColor = XL_PRIMARY
setup_sheet_view(ws, landscape=False)
ws.column_dimensions["G"].width = 22
ws.column_dimensions["H"].width = 68
principles = [
    ("设计原则", "具体内容"),
    ("数据库与编码", "MySQL 8.0；InnoDB；utf8mb4 / utf8mb4_unicode_ci；数据库名financial_analysis。"),
    ("字段命名", "小写snake_case；布尔字段使用is_/require_/notify_前缀；编码字段使用_code；时间字段使用_at。"),
    ("字段类型", "金额DECIMAL(20,4)，指标DECIMAL(20,6)，主键BIGINT，枚举VARCHAR，结构化扩展JSON。"),
    ("主键", "业务主表使用BIGINT AUTO_INCREMENT代理键；角色等稳定编码可使用自然主键。"),
    ("外键", "显式建立FK；默认ON DELETE RESTRICT，从属私有数据按需CASCADE，历史引用按需SET NULL。"),
    ("非空约束", "标识、关联、期间、状态和必填业务字段NOT NULL；源表空白金额保持NULL。"),
    ("默认值", "状态、单位、创建时间给默认值；可空字段默认NULL；不使用0代替缺失金额。"),
    ("索引", "所有外键、正式数据唯一键、公司+期间、指标趋势、用户历史、未读消息建立索引。"),
    ("时间与审计", "created_at默认当前时间，updated_at自动更新；sys_log只增不删，参数保存前后值。"),
    ("其他", "执行初始化脚本会删除同名表，须先备份；行业20项本期由应用枚举维护；阈值变更不改历史结果。"),
]
for row, (left, right) in enumerate(principles, start=4):
    ws.cell(row=row, column=7, value=left)
    ws.cell(row=row, column=8, value=right)
    for col in (7, 8):
        cell = ws.cell(row=row, column=col)
        cell.border = THIN_BORDER
        cell.alignment = Alignment(horizontal="left", vertical="top", wrap_text=True)
        if row == 4:
            cell.fill = PatternFill("solid", fgColor=XL_PRIMARY)
            cell.font = Font(name="黑体", size=11, bold=True, color=XL_HEADER_TEXT)
            cell.alignment = Alignment(horizontal="center", vertical="center")
        else:
            cell.fill = PatternFill("solid", fgColor=XL_LIGHT if row % 2 else XL_WHITE)
            cell.font = Font(name="宋体", size=10, bold=(col == 7), color=XL_TEXT)
ws.print_area = "G4:H14"


# 4. One worksheet per table, preserving the template's B:P field dictionary layout
TABLE_HEADERS = ["序号", "中文名称", "英文名称", "是否为空", "类型", "大小", "精度", "小数", "默认", "主键", "候选键", "外键", "索引", "检验规则", "注释"]
COLUMN_WIDTHS = {"A": 1.9, "B": 3.3, "C": 21.7, "D": 26.8, "E": 7.2, "F": 15.4, "G": 10.2, "H": 11.5, "I": 5.2, "J": 11.5, "K": 7.3, "L": 8.0, "M": 10.0, "N": 8.0, "O": 10.0, "P": 21.8}

for table_def in TABLES:
    name = table_def["name"]
    if len(name) > 31:
        raise ValueError(f"Sheet name too long: {name}")
    ws = wb.create_sheet(name)
    ws.sheet_properties.tabColor = DOMAIN_COLORS[table_def["domain"]]
    setup_sheet_view(ws)
    for col, width in COLUMN_WIDTHS.items():
        ws.column_dimensions[col].width = width

    style_merged_row(ws, 2, 2, 16, "数据库设计说明书", PatternFill("solid", fgColor=XL_PRIMARY),
                     Font(name="黑体", size=18, bold=True, color=XL_HEADER_TEXT),
                     Alignment(horizontal="center", vertical="center"), 32)

    for start, end, value in [(2, 4, "表描述"), (5, 9, table_def["description"]), (10, 11, "设计日期"), (12, 16, DESIGN_DATE)]:
        cell = style_merged_row(ws, 3, start, end, value, PatternFill("solid", fgColor=XL_LIGHT),
                                Font(name="宋体", size=10, bold=(start in {2, 10}), color=XL_TEXT),
                                Alignment(horizontal="center" if start in {2, 10, 12} else "left", vertical="center", wrap_text=True), 28)
    for start, end, value in [(2, 4, "表英文名"), (5, 9, name), (10, 11, "表中文名"), (12, 16, table_def["comment"])]:
        style_merged_row(ws, 4, start, end, value, PatternFill("solid", fgColor=XL_LIGHT),
                         Font(name="Times New Roman" if start == 5 else "宋体", size=10, bold=(start in {2, 10}), color=XL_TEXT),
                         Alignment(horizontal="center", vertical="center", wrap_text=True), 24)

    for col, header in enumerate(TABLE_HEADERS, start=2):
        cell = ws.cell(row=5, column=col, value=header)
        cell.fill = PatternFill("solid", fgColor=XL_PRIMARY)
        cell.font = Font(name="黑体", size=10, bold=True, color=XL_HEADER_TEXT)
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        cell.border = HEADER_BORDER
    ws.row_dimensions[5].height = 28

    field_start = 6
    for offset, field in enumerate(table_def["fields"]):
        row = field_start + offset
        base, size, precision, scale = parse_sql_type(field["type"])
        default = field["default"] if field["default"] is not None else ("NULL" if field["null"] else "无")
        values = [
            offset + 1, field["comment"], field["name"], "是" if field["null"] else "否",
            base, size, precision, scale, default, "PK" if field["pk"] else "",
            unique_labels(table_def, field["name"]),
            ("FK→" + field["fk"]) if field["fk"] else "", index_label(table_def, field["name"]),
            check_labels(table_def, field["name"]), field["comment"],
        ]
        for col, value in enumerate(values, start=2):
            cell = ws.cell(row=row, column=col, value=value)
            cell.border = THIN_BORDER
            cell.font = Font(name="Times New Roman" if col in {4, 6, 7, 8, 9, 10, 12, 13, 14, 15} else "宋体", size=9, color=XL_TEXT)
            cell.alignment = Alignment(horizontal="center" if col not in {3, 15, 16} else "left", vertical="top", wrap_text=True)
            if offset % 2 == 1:
                cell.fill = PatternFill("solid", fgColor=XL_LIGHT)
            if field["pk"] and col in {3, 4, 11}:
                cell.fill = PatternFill("solid", fgColor=XL_PRIMARY_LIGHT)
                cell.font = Font(name="Times New Roman" if col == 4 else "宋体", size=9, bold=True, color=XL_PRIMARY)
            if field["fk"] and col == 13:
                cell.fill = PatternFill("solid", fgColor=XL_WARNING)

    end_row = field_start + len(table_def["fields"])
    style_merged_row(ws, end_row, 2, 16, "END", PatternFill("solid", fgColor=XL_PRIMARY_LIGHT),
                     Font(name="Times New Roman", size=10, bold=True, color=XL_PRIMARY),
                     Alignment(horizontal="right", vertical="center"), 22)
    ws.auto_filter.ref = f"B5:P{end_row - 1}"
    ws.freeze_panes = "B6"
    ws.print_title_rows = "1:5"
    ws.print_area = f"B2:P{end_row}"

# Sanity checks and save
names = [t["name"] for t in TABLES]
assert len(names) == len(set(names)), "Duplicate table names"
assert len(TABLES) == 29, f"Expected 29 tables, got {len(TABLES)}"
wb.save(OUTPUT_XLSX)
print(f"output={OUTPUT_XLSX}")
print(f"tables={len(TABLES)} relationships={len(relationships)} sheets={len(wb.sheetnames)}")
