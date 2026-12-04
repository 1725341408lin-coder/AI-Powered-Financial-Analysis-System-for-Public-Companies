# -*- coding: utf-8 -*-
"""生成概要设计所需的全部示意图：系统结构图、8个模块结构图、8个类图。"""
import os
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "figures")
os.makedirs(OUT, exist_ok=True)

F_BOLD = "C:/Windows/Fonts/msyhbd.ttc"
F_REG = "C:/Windows/Fonts/msyh.ttc"

def font(sz, bold=False):
    return ImageFont.truetype(F_BOLD if bold else F_REG, sz)

# 配色
C_BG = (255, 255, 255)
C_BOX = (222, 235, 247)      # 浅蓝
C_BOX2 = (233, 242, 233)     # 浅绿
C_BOX3 = (252, 243, 220)     # 浅黄
C_BOX4 = (242, 230, 244)     # 浅紫
C_LINE = (70, 70, 70)
C_TITLE = (31, 78, 121)
C_HEADER = (44, 62, 80)

def new_canvas(w, h):
    img = Image.new("RGB", (w, h), C_BG)
    return img, ImageDraw.Draw(img)

def text(d, x, y, s, sz=20, fill=C_LINE, bold=False, anchor=None):
    d.text((x, y), s, font=font(sz, bold), fill=fill, anchor=anchor)

def box(d, x, y, w, h, title, lines=None, fill=C_BOX, title_fill=None, sz=18, line_sz=14, title_color=(0,0,0)):
    d.rounded_rectangle([x, y, x+w, y+h], radius=8, fill=fill, outline=(120,120,120), width=2)
    # 标题居中
    tf = font(sz, True)
    tw = d.textlength(title, font=tf)
    d.text((x + (w - tw)//2, y + 6), title, font=tf, fill=title_color)
    if lines:
        yc = y + sz + 10
        lf = font(line_sz)
        for ln in lines:
            d.text((x + 8, yc), ln, font=lf, fill=(40,40,40))
            yc += line_sz + 3
    return (x, y, w, h)

def arrow(d, x1, y1, x2, y2):
    d.line([x1, y1, x2, y2], fill=C_LINE, width=2)
    # 简单箭头
    import math
    ang = math.atan2(y2-y1, x2-x1)
    L = 10
    for da in (0.5, -0.5):
        d.line([x2, y2, x2 - L*math.cos(ang-da), y2 - L*math.sin(ang-da)], fill=C_LINE, width=2)

# ============ 图2-1 系统结构图（分层） ============
def sys_structure():
    W, H = 1500, 1050
    img, d = new_canvas(W, H)
    text(d, W//2, 20, "系统结构图（分层架构）", sz=30, fill=C_TITLE, bold=True, anchor="ma")

    # 表现层
    box(d, 100, 70, 1300, 120, "表现层（前端）",
        ["Vue3 + Vite + Element Plus + ECharts + Axios"], fill=C_BOX2)
    # 控制层
    controllers = ["AuthController", "CompanyController", "ImportController",
                   "ReportController", "IndicatorController", "AlertController",
                   "AnalysisController", "ComparisonController", "ChatController",
                   "AdminController", "NotificationController"]
    box(d, 100, 220, 1300, 120, "控制层（Controller）· 前缀 /api",
        [" / ".join(controllers[:6]), " / ".join(controllers[6:])], fill=C_BOX)
    # 业务层
    box(d, 100, 370, 1300, 120, "业务层（Service）",
        ["各 Service 接口 + ServiceImpl 实现，封装状态机 / 指标公式 / 校验规则"], fill=C_BOX3)
    # 持久层
    box(d, 100, 520, 1300, 120, "持久层（Mapper）",
        ["MyBatis Mapper + XML，访问 MySQL 8.0 数据库 financial_analysis"], fill=C_BOX4)
    # 数据层
    box(d, 100, 670, 1300, 90, "数据层（MySQL 8 · utf8mb4 · InnoDB）",
        ["29 张表 · 3 视图 · 52 外键"], fill=(240, 240, 240))
    # 横切
    box(d, 100, 790, 1300, 110, "横切关注点",
        ["LoginInterceptor 统一鉴权 · TokenProvider(JWT HMAC-SHA256) · GlobalExceptionHandler · Constants",
         "PasswordEncoder(BCrypt) · AI 大模型网关(AIGateway) · 审计日志 SysLog"], fill=(255, 235, 235))

    # 箭头
    for yy in (190, 340, 490, 640):
        arrow(d, W//2, yy, W//2, yy+30)
    arrow(d, W//2, 760, W//2, 790)

    img.save(os.path.join(OUT, "fig_system.png"))
    print("fig_system ok")

# ============ 模块结构图（通用：控制器/业务/持久/表 四层） ============
def mod_structure(idx, title, controller, services, mappers, entities, tables):
    W, H = 1300, 640
    img, d = new_canvas(W, H)
    text(d, W//2, 20, f"图3-{idx*2-1}  {title}模块结构图", sz=26, fill=C_TITLE, bold=True, anchor="ma")

    col_w = 300
    cols = [
        ("控制器（Controller）", controller, C_BOX, 90),
        ("业务层（Service）", services, C_BOX3, 200),
        ("持久层（Mapper）", mappers, C_BOX4, 310),
        ("实体 / 数据表（Entity）", entities + ["", "── 表 ──"] + tables, C_BOX2, 420),
    ]
    x = 40
    for name, items, color, _ in cols:
        box(d, x, 60, col_w, 520, name, items, fill=color, sz=18, line_sz=14)
        x += col_w + 20

    # 横向箭头
    for i in range(3):
        x1 = 40 + col_w + (col_w+20)*i
        x2 = x1 + 20
        arrow(d, x1, 320, x2, 320)

    img.save(os.path.join(OUT, f"fig_mod{idx}_struct.png"))
    print(f"fig_mod{idx}_struct ok")

# ============ 类图（通用：类框 + 依赖箭头） ============
def mod_class(idx, title, classes):
    # classes: list of (类名, 职责简短, 类型)  类型: C=控制器 S=业务 M=持久 E=实体
    W, H = 1300, 620
    img, d = new_canvas(W, H)
    text(d, W//2, 20, f"图3-{idx*2}  {title}模块类图", sz=26, fill=C_TITLE, bold=True, anchor="ma")

    n = len(classes)
    bw = 260
    gap = 20
    total = n*bw + (n-1)*gap
    x0 = (W - total)//2
    y = 90
    h = 380
    color_map = {"C": C_BOX, "S": C_BOX3, "M": C_BOX4, "E": C_BOX2}
    centers = []
    for i, (name, desc, ctype) in enumerate(classes):
        x = x0 + i*(bw+gap)
        fill = color_map.get(ctype, C_BOX)
        # 类型标签
        tlabel = {"C": "«Controller»", "S": "«Service»", "M": "«Mapper»", "E": "«Entity»"}.get(ctype, "")
        box(d, x, y, bw, h, name, [tlabel, desc], fill=fill, sz=20, line_sz=15)
        centers.append((x + bw//2, y))
        # 类型图例
        text(d, x + 10, y + h - 30, tlabel, sz=14, fill=(120,120,120))

    # 依赖箭头：C -> S -> M -> E（按顺序）
    for i in range(n-1):
        arrow(d, centers[i][0], y - 10, centers[i+1][0], y - 10)

    img.save(os.path.join(OUT, f"fig_mod{idx}_class.png"))
    print(f"fig_mod{idx}_class ok")

# ============ 模块元数据 ============
MODULES = [
    dict(idx=1, title="用户与认证",
         controller=["AuthController", "UserController"],
         services=["AuthService / AuthServiceImpl", "UserService / UserServiceImpl"],
         mappers=["UserMapper", "RoleMapper", "UserPreferenceMapper"],
         entities=["SysUser", "SysRole", "SysUserPreference"],
         tables=["sys_user", "sys_role", "sys_user_preference"],
         classes=[("AuthController", "注册/登录/个人资料入口", "C"),
                  ("AuthService", "登录校验、令牌签发、资料查询", "S"),
                  ("UserMapper", "访问 sys_user / sys_role", "M"),
                  ("SysUser", "账号与角色，password 仅写不读", "E")]),
    dict(idx=2, title="公司档案管理",
         controller=["CompanyController", "FollowController"],
         services=["CompanyService / CompanyServiceImpl", "FollowService / FollowServiceImpl"],
         mappers=["CompanyMapper", "CompanyYearScopeMapper", "FollowMapper"],
         entities=["CompanyInfo", "CompanyYearScope", "UserCompanyFollow"],
         tables=["company_info", "company_year_scope", "user_company_follow"],
         classes=[("CompanyController", "公司档案与关注接口入口", "C"),
                  ("CompanyService", "公司档案、年度覆盖范围维护", "S"),
                  ("CompanyMapper", "访问 company_info 等表", "M"),
                  ("CompanyInfo", "上市公司档案实体", "E")]),
    dict(idx=3, title="报表导入与校验",
         controller=["ImportController", "ReportController", "ValidationController"],
         services=["ImportService / ImportServiceImpl", "ReportService / ReportServiceImpl", "ValidationService / ValidationServiceImpl"],
         mappers=["ImportBatchMapper", "FinancialReportMapper", "ReportItemMapper", "ImportErrorMapper", "ReportValidationMapper", "StatementItemDefMapper"],
         entities=["ImportBatch", "FinancialReport", "ReportItem", "ImportError", "ReportValidation", "StatementItemDef"],
         tables=["import_batch", "financial_report", "report_item", "import_error", "report_validation", "statement_item_def"],
         classes=[("ImportController", "导入/报表/校验接口入口", "C"),
                  ("ImportService", "批次导入、部分成功、归档", "S"),
                  ("ReportItemMapper", "长表事实数据读写", "M"),
                  ("FinancialReport", "报告头（口径/期间/状态）", "E")]),
    dict(idx=4, title="指标计算与预警",
         controller=["IndicatorController", "AlertController"],
         services=["IndicatorService / IndicatorServiceImpl", "AlertService / AlertServiceImpl"],
         mappers=["FinancialIndicatorMapper", "IndicatorAlertMapper"],
         entities=["FinancialIndicator", "IndicatorAlert"],
         tables=["financial_indicator", "indicator_alert"],
         classes=[("IndicatorController", "指标与预警接口入口", "C"),
                  ("IndicatorService", "按公式计算指标、趋势", "S"),
                  ("FinancialIndicatorMapper", "指标事实读写", "M"),
                  ("IndicatorAlert", "阈值触发的预警实体", "E")]),
    dict(idx=5, title="智能分析",
         controller=["AnalysisController"],
         services=["AnalysisService / AnalysisServiceImpl", "ReportExportService / ReportExportServiceImpl"],
         mappers=["AnalysisPlanMapper", "AnalysisPlanIndicatorMapper", "AnalysisTaskMapper", "AnalysisResultMapper", "AnalysisReportMapper"],
         entities=["AnalysisPlan", "AnalysisPlanIndicator", "AnalysisTask", "AnalysisResult", "AnalysisReport"],
         tables=["analysis_plan", "analysis_plan_indicator", "analysis_task", "analysis_result", "analysis_report"],
         classes=[("AnalysisController", "分析方案/任务/报告接口入口", "C"),
                  ("AnalysisService", "方案、任务编排、结果生成", "S"),
                  ("AnalysisTaskMapper", "任务队列与状态读写", "M"),
                  ("AnalysisResult", "结果/图表/结论实体", "E")]),
    dict(idx=6, title="对比分析",
         controller=["ComparisonController"],
         services=["ComparisonService / ComparisonServiceImpl"],
         mappers=["ComparisonViewMapper", "ComparisonViewCompanyMapper"],
         entities=["ComparisonView", "ComparisonViewCompany"],
         tables=["comparison_view", "comparison_view_company"],
         classes=[("ComparisonController", "多公司对比接口入口", "C"),
                  ("ComparisonService", "2–5 公司同指标对比编排", "S"),
                  ("ComparisonViewMapper", "对比视图配置读写", "M"),
                  ("ComparisonView", "对比视图配置实体", "E")]),
    dict(idx=7, title="智能对话助手",
         controller=["ChatController"],
         services=["ChatService / ChatServiceImpl", "AIGatewayService / AIGatewayServiceImpl"],
         mappers=["ChatSessionMapper", "ChatMessageMapper", "ChatSourceMapper"],
         entities=["ChatSession", "ChatMessage", "ChatSource"],
         tables=["chat_session", "chat_message", "chat_source"],
         classes=[("ChatController", "会话/消息接口入口", "C"),
                  ("ChatService", "会话管理、流式生成", "S"),
                  ("ChatMessageMapper", "消息读写", "M"),
                  ("ChatSource", "AI 回答引用溯源实体", "E")]),
    dict(idx=8, title="后台管理与消息通知",
         controller=["AdminController", "NotificationController", "AnnouncementController", "ParamController", "LogController"],
         services=["AdminService / AdminServiceImpl", "NotificationService / NotificationServiceImpl", "AnnouncementService / AnnouncementServiceImpl", "ParamService / ParamServiceImpl", "LogService / LogServiceImpl"],
         mappers=["DictMapper", "ParamMapper", "LogMapper", "AnnouncementMapper", "NotificationMapper"],
         entities=["SysDict", "SysParam", "SysLog", "SysAnnouncement", "Notification"],
         tables=["sys_dict", "sys_param", "sys_log", "sys_announcement", "notification"],
         classes=[("AdminController", "后台管理/消息接口入口", "C"),
                  ("ParamService", "评分权重、预警阈值维护", "S"),
                  ("NotificationMapper", "站内消息读写", "M"),
                  ("SysParam", "系统参数实体", "E")]),
]

if __name__ == "__main__":
    sys_structure()
    for m in MODULES:
        mod_structure(m["idx"], m["title"], m["controller"], m["services"],
                      m["mappers"], m["entities"], m["tables"])
        mod_class(m["idx"], m["title"], m["classes"])
    print("ALL DONE")
