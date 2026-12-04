const fs = require("fs");
const path = require("path");
const {
  Document, Packer, Paragraph, TextRun, Table, TableRow, TableCell,
  Header, Footer, AlignmentType, HeadingLevel, BorderStyle, WidthType,
  ShadingType, VerticalAlign, PageNumber, PageBreak, LevelFormat, ImageRun
} = require("C:/Users/Administrator/AppData/Roaming/npm/node_modules/docx");

const FIG = path.join(__dirname, "..", "figures");
const ER_CORE = path.join(__dirname, "..", "数据库设计成果", "基于AI智能体的上市公司财务分析系统_ER图_财务核心.png");

const FONT = { ascii: "Times New Roman", eastAsia: "宋体", hAnsi: "Times New Roman" };
const CW = 9026;

function r(text, o = {}) { return new TextRun(Object.assign({ text, font: FONT }, o)); }
function h1(text) { return new Paragraph({ heading: HeadingLevel.HEADING_1, children: [r(text, { bold: true, size: 30, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } })] }); }
function h2(text) { return new Paragraph({ heading: HeadingLevel.HEADING_2, children: [r(text, { bold: true, size: 26, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } })] }); }
function h3(text) { return new Paragraph({ heading: HeadingLevel.HEADING_3, children: [r(text, { bold: true, size: 23, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } })] }); }
function p(text, o = {}) { return new Paragraph(Object.assign({ children: [r(text)], spacing: { after: 120, line: 300 } }, o)); }
function caption(text) { return new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 40, after: 160 }, children: [r(text, { bold: true, size: 20 })] }); }
function img(file, w, h) { return new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 80, after: 40 }, children: [new ImageRun({ type: "png", data: fs.readFileSync(file), transformation: { width: w, height: h } })] }); }

const border = { style: BorderStyle.SINGLE, size: 1, color: "AAAAAA" };
const borders = { top: border, bottom: border, left: border, right: border };
const cellM = { top: 50, bottom: 50, left: 90, right: 90 };
function th(text, w, size) {
  return new TableCell({ borders, width: { size: w, type: WidthType.DXA }, verticalAlign: VerticalAlign.CENTER, shading: { fill: "2E5B8F", type: ShadingType.CLEAR }, margins: cellM, children: [new Paragraph({ children: [r(text, { bold: true, color: "FFFFFF", size: size || 19 })] })] });
}
function td(text, w, size) {
  return new TableCell({ borders, width: { size: w, type: WidthType.DXA }, verticalAlign: VerticalAlign.CENTER, margins: cellM, children: [new Paragraph({ children: [r(text, { size: size || 19 })] })] });
}
function table(headers, widths, rows, size) {
  const hr = new TableRow({ tableHeader: true, children: headers.map((x, i) => th(x, widths[i], size)) });
  const body = rows.map(cells => new TableRow({ children: cells.map((c, i) => td(c, widths[i], size)) }));
  return new Table({ width: { size: CW, type: WidthType.DXA }, columnWidths: widths, rows: [hr, ...body] });
}

// ============ 模块数据 ============
const MODULES = [
  { name: "用户与认证", fig: 1,
    funcs: [
      ["用户注册", "注册账号，角色固定；登录账号唯一（username 唯一约束）"],
      ["账号登录", "账号密码登录，校验通过后返回 {token, user}"],
      ["获取个人信息", "返回当前登录用户资料（不含密码哈希）"],
      ["角色与权限", "区分 admin/analyst/user/data 四类角色，由拦截器统一校验登录态与角色"],
      ["密码安全", "密码采用 BCrypt 加盐哈希存储，数据库不保存明文，任何接口不返回密码"],
      ["令牌签名", "登录令牌采用 JWT HMAC-SHA256 签名签发与校验，防止伪造与篡改"],
    ],
    components: [
      ["AuthController（控制器）", "注册 / 登录 / 个人资料 接口入口"],
      ["AuthService / AuthServiceImpl（业务）", "登录、注册、资料查询、令牌签发"],
      ["UserMapper（持久）", "访问 sys_user / sys_role 表"],
      ["SysUser（实体）", "对应 sys_user 表，password_hash 字段仅写不读"],
      ["LoginInterceptor（拦截器）", "统一校验 token，写入用户上下文 UserContext"],
      ["TokenProvider（安全组件）", "JWT HMAC-SHA256 签名签发与校验"],
    ],
    apiShort: [
      ["POST /api/auth/register", "用户注册"],
      ["POST /api/auth/login", "登录并返回 token"],
      ["GET /api/user/profile", "获取当前用户资料"],
      ["GET /api/users", "分页查询用户（管理员）"],
      ["PUT /api/users/{id}", "修改用户（角色/状态）"],
      ["PUT /api/users/{id}/password", "重置/修改密码"],
      ["PUT /api/users/{id}/preferences", "更新个人偏好"],
    ],
    apiDetail: [
      ["register", "POST /api/auth/register", "用户注册", "SysUser(in): username/password/real_name 必填", "Result<Void>", "调用 AuthService.register 写入 sys_user 表", "登录账号需唯一，重复注册返回业务异常"],
      ["login", "POST /api/auth/login", "账号登录", "Map(in): username, password", "Result<Map{token,user}>", "校验账号密码，返回 JWT 令牌与用户资料", "密码错误或账号不存在返回 400"],
      ["profile", "GET /api/user/profile", "获取个人信息", "无", "Result<SysUser>", "返回当前登录用户资料（不含密码哈希）", "未登录由拦截器返回 401"],
      ["list", "GET /api/users", "用户列表", "page/size, username, role_code, status", "Result<PageResult<SysUser>>", "分页查询用户，支持按角色/状态过滤", "需 admin 角色"],
      ["update", "PUT /api/users/{id}", "修改用户", "Long id(路径), SysUser(in)", "Result<Void>", "修改姓名、角色、状态等字段", "角色码须存在于 sys_role"],
      ["password", "PUT /api/users/{id}/password", "重置密码", "Long id(路径), Map(in): password", "Result<Void>", "BCrypt 加盐哈希后更新 password_hash", "密码强度按系统参数约束"],
      ["preferences", "PUT /api/users/{id}/preferences", "更新偏好", "SysUserPreference(in): 默认公司/年度/通知开关", "Result<Void>", "更新 sys_user_preference 记录", "通知站内开关必达（notify_inapp=1）"],
    ] },
  { name: "公司档案管理", fig: 2,
    funcs: [
      ["公司列表", "分页 + 筛选（证券代码/行业/状态）+ 排序"],
      ["公司详情", "返回公司档案及年度覆盖范围 company_year_scope"],
      ["公司档案维护", "新增/修改/停用；有报告的公司只允许停用，不允许删除"],
      ["年度覆盖范围", "维护各年度应覆盖的三大报表范围，是数据完整度计算分母"],
      ["关注公司", "工作台关注列表，实现用户与公司多对多关系"],
    ],
    components: [
      ["CompanyController（控制器）", "公司档案与关注接口入口"],
      ["CompanyService / CompanyServiceImpl（业务）", "公司档案、年度覆盖范围维护"],
      ["FollowService / FollowServiceImpl（业务）", "关注列表维护"],
      ["CompanyMapper（持久）", "访问 company_info / company_year_scope / user_company_follow"],
      ["CompanyInfo（实体）", "上市公司档案数据载体"],
    ],
    apiShort: [
      ["GET /api/companies", "分页查询公司"],
      ["POST /api/companies", "新增公司档案（数据管理员）"],
      ["PUT /api/companies/{id}", "修改公司档案"],
      ["GET /api/companies/{id}", "公司详情（含覆盖范围）"],
      ["POST /api/users/{uid}/follows", "关注公司"],
      ["DELETE /api/users/{uid}/follows/{companyId}", "取消关注"],
    ],
    apiDetail: [
      ["list", "GET /api/companies", "公司列表", "page/size, stock_code, industry_code, status", "Result<PageResult<CompanyInfo>>", "分页查询公司，支持按证券代码/行业/状态过滤", "所有角色可访问"],
      ["create", "POST /api/companies", "新增公司", "CompanyInfo(in): 证券代码/名称/行业等", "Result<Long>", "新增公司档案，证券代码唯一", "需 data 角色；证券代码重复返回 400"],
      ["update", "PUT /api/companies/{id}", "修改公司", "Long id(路径), CompanyInfo(in)", "Result<Void>", "修改公司档案字段", "有报告的公司只允许停用，不允许删除"],
      ["detail", "GET /api/companies/{id}", "公司详情", "Long id(路径)", "Result<CompanyInfo>", "返回公司档案及年度覆盖范围", "—"],
      ["follow", "POST /api/users/{uid}/follows", "关注公司", "company_id(in), sort_no(in)", "Result<Void>", "写入 user_company_follow", "同一用户公司唯一，重复关注幂等"],
      ["unfollow", "DELETE /api/users/{uid}/follows/{companyId}", "取消关注", "Long companyId(路径)", "Result<Void>", "删除关注记录", "仅本人可操作"],
    ] },
  { name: "报表导入与校验", fig: 3,
    funcs: [
      ["发起导入", "三大报表文件导入，异步批次处理，支持部分成功"],
      ["导入进度", "批次状态、成功/失败行数统计、错误报告位置"],
      ["错误报告", "逐行错误明细（import_error）下载"],
      ["数据归档", "data_status 置 1，并写入校验结果"],
      ["强校验", "资产=负债+权益、现金流勾稽等 ERROR 规则（分析源表验证 100% 成立）"],
      ["预警检查", "货币资金 vs 现金等价物、净利润差异等 WARNING 规则，只预警不调平"],
    ],
    components: [
      ["ImportController（控制器）", "导入批次接口入口 /api/import"],
      ["ImportService / ImportServiceImpl（业务）", "批次导入、部分成功、归档"],
      ["ValidationService / ValidationServiceImpl（业务）", "强校验与预警检查"],
      ["FinancialReportMapper（持久）", "访问 financial_report / report_item"],
      ["FinancialReport（实体）", "报告头：口径/期间/归档状态"],
      ["ReportItem（实体）", "长表事实数据：科目金额/来源行列/质量状态"],
    ],
    apiShort: [
      ["POST /api/import/batches", "发起导入批次"],
      ["GET /api/import/batches/{id}", "查询导入进度"],
      ["GET /api/import/batches/{id}/errors", "下载错误报告"],
      ["POST /api/import/batches/{id}/archive", "归档导入结果"],
      ["GET /api/import/validation", "查询校验结果"],
      ["GET /api/reports", "分页查询报表头"],
      ["GET /api/reports/{id}/items", "报表明细（长表）"],
    ],
    apiDetail: [
      ["createBatch", "POST /api/import/batches", "发起导入", "company_id/year/文件(in)", "Result<Long(batch_id)>", "创建 import_batch 并异步解析", "需 data 角色；超过 import.max_rows 拒绝"],
      ["progress", "GET /api/import/batches/{id}", "导入进度", "Long id(路径)", "Result<ImportBatch>", "返回状态、成功/失败行数统计", "状态机 PENDING→PARSING→SUCCESS/FAILED"],
      ["errors", "GET /api/import/batches/{id}/errors", "错误报告", "Long id(路径)", "Result<List<ImportError>>", "逐行返回失败位置、原始数据、原因", "支持下载错误报告文件"],
      ["archive", "POST /api/import/batches/{id}/archive", "归档", "Long id(路径)", "Result<Void>", "data_status 置 1 并触发校验", "ERROR 校验失败阻止归档"],
      ["validation", "GET /api/import/validation", "校验结果", "company_id/report_date(in)", "Result<List<ReportValidation>>", "返回 ERROR/WARNING 分级校验结果", "差异只记录，不自动调平"],
      ["reports", "GET /api/reports", "报表头列表", "company_id/year/statement_type/scope", "Result<PageResult<FinancialReport>>", "按公司/年度/报表类型/口径过滤", "—"],
      ["items", "GET /api/reports/{id}/items", "报表明细", "Long id(路径)", "Result<List<ReportItem>>", "按 display_order 返回科目金额", "长表模型，金额空值保持 NULL"],
    ] },
  { name: "指标计算与预警", fig: 4,
    funcs: [
      ["指标计算", "按统一公式计算 15 项指标（毛利率/ROE/资产负债率等），零分母保护"],
      ["指标查询", "分页查询、按公司/指标/期间过滤"],
      ["指标趋势", "LAG 窗口函数计算环比与变化率"],
      ["阈值预警", "资产负债率/应收周转/净现比等阈值触发预警"],
      ["预警处理", "预警确认/解决，处理留痕"],
    ],
    components: [
      ["IndicatorController（控制器）", "指标与预警接口入口"],
      ["IndicatorService / IndicatorServiceImpl（业务）", "指标公式计算、趋势"],
      ["AlertService / AlertServiceImpl（业务）", "阈值判断、预警处理"],
      ["FinancialIndicatorMapper（持久）", "访问 financial_indicator / indicator_alert"],
      ["FinancialIndicator（实体）", "期间指标：指标值/公式/计算状态"],
    ],
    apiShort: [
      ["GET /api/indicators", "指标分页查询"],
      ["GET /api/indicators/trend", "指标趋势（环比）"],
      ["POST /api/indicators/calc", "触发指标计算"],
      ["GET /api/alerts", "预警列表"],
      ["PUT /api/alerts/{id}/status", "处理预警"],
    ],
    apiDetail: [
      ["list", "GET /api/indicators", "指标查询", "company_id/indicator_code/report_type", "Result<PageResult<FinancialIndicator>>", "按公司/指标/期间过滤", "无法计算时 indicator_value 为 NULL"],
      ["trend", "GET /api/indicators/trend", "指标趋势", "company_id/indicator_code", "Result<List<Trend>>", "LAG 计算环比与变化率", "基于 v_financial_indicator_trend 视图"],
      ["calc", "POST /api/indicators/calc", "触发计算", "company_id/report_date(in)", "Result<Void>", "按公式重算并写 financial_indicator", "公式使用 NULLIF 防零分母"],
      ["alerts", "GET /api/alerts", "预警列表", "alert_status(in)", "Result<List<IndicatorAlert>>", "PENDING/ACKNOWLEDGED/RESOLVED 过滤", "已读通知不取消预警"],
      ["handle", "PUT /api/alerts/{id}/status", "处理预警", "Long id(路径), alert_status(in)", "Result<Void>", "确认或解决，记录处理人/时间", "预警说明不含投资建议"],
    ] },
  { name: "智能分析", fig: 5,
    funcs: [
      ["分析方案", "创建/查询方案（公司+年度区间+指标集合），支持共享"],
      ["分析任务", "发起分析任务，排队/执行/重试/取消"],
      ["分析结果", "指标结果、图表数据、评分明细、文本结论"],
      ["报告导出", "按模板生成分析报告 WORD/PDF/EXCEL"],
    ],
    components: [
      ["AnalysisController（控制器）", "分析方案/任务/报告接口入口"],
      ["AnalysisService / AnalysisServiceImpl（业务）", "方案、任务编排、结果生成"],
      ["ReportExportService / ReportExportServiceImpl（业务）", "报告模板渲染导出"],
      ["AnalysisTaskMapper（持久）", "访问 analysis_plan / analysis_task / analysis_result"],
      ["AnalysisTask（实体）", "任务队列与状态机"],
      ["AnalysisResult（实体）", "结果：图表/评分/结论"],
    ],
    apiShort: [
      ["POST /api/analysis/plans", "创建分析方案"],
      ["GET /api/analysis/plans", "我的分析方案"],
      ["POST /api/analysis/tasks", "发起分析任务"],
      ["GET /api/analysis/tasks/{id}", "任务状态/进度"],
      ["GET /api/analysis/tasks/{id}/results", "分析结果"],
      ["POST /api/analysis/reports/export", "导出分析报告"],
    ],
    apiDetail: [
      ["createPlan", "POST /api/analysis/plans", "创建方案", "AnalysisPlan(in): 公司/年度区间/指标集合", "Result<Long>", "写入 analysis_plan 及指标关联", "指标集合规范化关联，替代逗号分隔"],
      ["plans", "GET /api/analysis/plans", "我的方案", "share_scope(in)", "Result<List<AnalysisPlan>>", "返回我的及共享方案", "—"],
      ["createTask", "POST /api/analysis/tasks", "发起任务", "plan_id/company_id/year(in)", "Result<Long(task_id)>", "创建 analysis_task 并入队", "状态机 DRAFT→QUEUED→RUNNING→SUCCESS"],
      ["taskStatus", "GET /api/analysis/tasks/{id}", "任务状态", "Long id(路径)", "Result<AnalysisTask>", "返回状态与进度百分比", "支持失败重试"],
      ["results", "GET /api/analysis/tasks/{id}/results", "分析结果", "Long id(路径)", "Result<List<AnalysisResult>>", "返回 result_json + conclusion_text", "—"],
      ["export", "POST /api/analysis/reports/export", "导出报告", "task_id/template_code/format(in)", "Result<String(file_path)>", "按模板渲染 WORD/PDF/EXCEL", "记录 analysis_report 留档"],
    ] },
  { name: "对比分析", fig: 6,
    funcs: [
      ["对比视图", "创建可复用的多公司、同指标、同年度区间对比配置"],
      ["对比结果", "2–5 家公司同指标并列数据"],
    ],
    components: [
      ["ComparisonController（控制器）", "对比分析接口入口"],
      ["ComparisonService / ComparisonServiceImpl（业务）", "对比配置与结果编排"],
      ["ComparisonViewMapper（持久）", "访问 comparison_view / comparison_view_company"],
      ["ComparisonView（实体）", "对比视图配置"],
    ],
    apiShort: [
      ["POST /api/comparisons", "创建多公司对比"],
      ["GET /api/comparisons", "对比视图列表"],
      ["GET /api/comparisons/{id}", "对比结果"],
    ],
    apiDetail: [
      ["create", "POST /api/comparisons", "创建对比", "view_name/indicator_code/years/companies(in)", "Result<Long>", "写入 comparison_view 及公司列表", "公司数量 2–5 家，由应用校验"],
      ["list", "GET /api/comparisons", "对比视图", "无", "Result<List<ComparisonView>>", "返回我的对比配置", "—"],
      ["result", "GET /api/comparisons/{id}", "对比结果", "Long id(路径)", "Result<List<Map>>", "同指标多公司并列数据", "按 display_order 排序"],
    ] },
  { name: "智能对话助手", fig: 7,
    funcs: [
      ["会话管理", "新建/历史/保存会话，数据范围（公司/年度）"],
      ["消息问答", "流式生成 AI 纯文本答案"],
      ["来源追溯", "结构化记录回答引用的报表科目/指标，保证可追溯"],
    ],
    components: [
      ["ChatController（控制器）", "会话/消息接口入口"],
      ["ChatService / ChatServiceImpl（业务）", "会话管理、消息流式生成"],
      ["AIGatewayService / AIGatewayServiceImpl（业务）", "大模型 API 网关"],
      ["ChatMessageMapper（持久）", "访问 chat_session / chat_message / chat_source"],
      ["ChatSource（实体）", "AI 回答引用来源（科目/指标）"],
    ],
    apiShort: [
      ["POST /api/chat/sessions", "新建会话"],
      ["GET /api/chat/sessions", "历史会话"],
      ["POST /api/chat/sessions/{id}/messages", "发送问题"],
      ["GET /api/chat/messages/{id}/sources", "答案引用来源"],
      ["PUT /api/chat/sessions/{id}/save", "保存到历史"],
    ],
    apiDetail: [
      ["createSession", "POST /api/chat/sessions", "新建会话", "title/company_id/year(in)", "Result<Long>", "创建 chat_session", "按用户隔离"],
      ["sessions", "GET /api/chat/sessions", "历史会话", "is_saved(in)", "Result<List<ChatSession>>", "按 is_saved + 最近消息排序", "—"],
      ["send", "POST /api/chat/sessions/{id}/messages", "发送问题", "content(in)", "Result<ChatMessage>", "流式生成 AI 答案并落库", "消息按会话序号递增"],
      ["sources", "GET /api/chat/messages/{id}/sources", "引用来源", "Long id(路径)", "Result<List<ChatSource>>", "返回 REPORT_ITEM/INDICATOR 溯源", "来源可追溯到具体科目/指标"],
      ["save", "PUT /api/chat/sessions/{id}/save", "保存会话", "Long id(路径)", "Result<Void>", "is_saved 置 1 加入历史", "—"],
    ] },
  { name: "后台管理与消息通知", fig: 8,
    funcs: [
      ["字典管理", "指标分类等可维护枚举维护"],
      ["参数管理", "评分权重/预警阈值/导入限制，记录修改原因"],
      ["审计日志", "登录/导入/参数修改/分析任务关键操作留痕，只增不删"],
      ["公告管理", "发布系统公告（草稿/发布/下线）"],
      ["站内通知", "指标预警/数据就绪/公告的站内消息及已读状态"],
    ],
    components: [
      ["AdminController（控制器）", "后台管理接口总入口 /api/admin、/api/system"],
      ["ParamService / ParamServiceImpl（业务）", "评分权重、预警阈值维护"],
      ["NotificationService / NotificationServiceImpl（业务）", "站内消息与公告"],
      ["SysParamMapper（持久）", "访问 sys_dict / sys_param / sys_log / notification"],
      ["SysParam（实体）", "系统参数：阈值/权重"],
    ],
    apiShort: [
      ["GET /api/notifications", "我的消息"],
      ["PUT /api/notifications/{id}/read", "标记已读"],
      ["GET /api/announcements", "公告列表"],
      ["POST /api/announcements", "发布公告（管理员）"],
      ["GET /api/system/params", "系统参数"],
      ["PUT /api/system/params/{key}", "修改参数"],
      ["GET /api/system/logs", "操作日志审计"],
    ],
    apiDetail: [
      ["notifications", "GET /api/notifications", "我的消息", "is_read(in)", "Result<List<Notification>>", "未读优先，按创建时间排序", "—"],
      ["read", "PUT /api/notifications/{id}/read", "标记已读", "Long id(路径)", "Result<Void>", "is_read 置 1 并记录 read_at", "—"],
      ["announcements", "GET /api/announcements", "公告列表", "无", "Result<List<SysAnnouncement>>", "仅返回 PUBLISHED 公告", "—"],
      ["publish", "POST /api/announcements", "发布公告", "title/content(in)", "Result<Long>", "创建公告并发布", "需 admin 角色"],
      ["params", "GET /api/system/params", "系统参数", "param_key(in)", "Result<List<SysParam>>", "评分权重/预警阈值/导入限制", "—"],
      ["updateParam", "PUT /api/system/params/{key}", "修改参数", "param_value/update_reason(in)", "Result<Void>", "更新参数并记录修改原因/人", "超出 value_min/max 范围拒绝"],
      ["logs", "GET /api/system/logs", "操作日志", "user_id/biz_type(in)", "Result<List<SysLog>>", "按用户/业务过滤审计日志", "日志只增不删"],
    ] },
];

// ============ 数据库数据 ============
const tableList = [
  ["系统与权限", "6", "sys_role, sys_user, sys_user_preference, sys_dict, sys_param, sys_log"],
  ["公司档案", "3", "company_info, company_year_scope, user_company_follow"],
  ["报告与导入", "6", "import_batch, financial_report, import_error, report_validation, statement_item_def, report_item"],
  ["指标与预警", "2", "financial_indicator, indicator_alert"],
  ["分析与对话", "10", "analysis_plan, analysis_plan_indicator, analysis_task, analysis_result, analysis_report, comparison_view, comparison_view_company, chat_session, chat_message, chat_source"],
  ["消息与通知", "2", "sys_announcement, notification"],
];

const relations = [
  ["sys_role", "sys_user", "role_code", "1:N", "RESTRICT"],
  ["sys_user", "sys_user_preference", "user_id", "1:1", "CASCADE"],
  ["company_info", "company_year_scope", "company_id", "1:N", "RESTRICT"],
  ["company_info", "financial_report", "company_id", "1:N", "RESTRICT"],
  ["financial_report", "report_item", "report_id", "1:N", "CASCADE"],
  ["statement_item_def", "report_item", "item_def_id", "1:N", "RESTRICT"],
  ["company_info", "financial_indicator", "company_id", "1:N", "RESTRICT"],
  ["financial_indicator", "indicator_alert", "indicator_id", "1:N", "CASCADE"],
  ["sys_user", "analysis_plan", "user_id", "1:N", "CASCADE"],
  ["analysis_plan", "analysis_plan_indicator", "plan_id", "1:N", "CASCADE"],
  ["analysis_task", "analysis_result", "task_id", "1:N", "CASCADE"],
  ["sys_user", "chat_session", "user_id", "1:N", "CASCADE"],
  ["chat_session", "chat_message", "session_id", "1:N", "CASCADE"],
  ["chat_message", "chat_source", "message_id", "1:N", "CASCADE"],
  ["sys_user", "notification", "user_id", "1:N", "CASCADE"],
  ["indicator_alert", "notification", "alert_id", "1:N", "SET NULL"],
];

const detailTables = [
  { title: "系统用户表（sys_user）", desc: "存储系统全部账号，区分 admin/analyst/user/data 四类角色；是多个业务表的外键引用来源。密码仅保存加盐哈希。",
    fields: [
      ["user_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "用户主键"],
      ["username", "VARCHAR(64)", "NOT NULL, UNIQUE", "—", "登录账号"],
      ["password_hash", "VARCHAR(255)", "NOT NULL", "—", "密码哈希（BCrypt）"],
      ["real_name", "VARCHAR(64)", "DEFAULT NULL", "—", "用户姓名"],
      ["role_code", "VARCHAR(16)", "NOT NULL", "FK", "角色编码，关联 sys_role"],
      ["status", "TINYINT", "NOT NULL DEFAULT 1", "—", "1 正常 / 0 停用"],
      ["fail_count", "SMALLINT", "NOT NULL DEFAULT 0", "—", "连续登录失败次数"],
      ["created_at", "DATETIME", "DEFAULT CURRENT_TIMESTAMP", "—", "创建时间"],
    ] },
  { title: "上市公司信息表（company_info）", desc: "维护可被分析的上市公司档案及固定行业口径；有报告的公司只允许停用。",
    fields: [
      ["company_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "公司主键"],
      ["stock_code", "VARCHAR(16)", "NOT NULL, UNIQUE", "—", "证券代码"],
      ["company_name", "VARCHAR(128)", "NOT NULL", "—", "公司名称"],
      ["industry_code", "VARCHAR(32)", "NOT NULL", "—", "所属行业编码"],
      ["industry_name", "VARCHAR(64)", "NOT NULL", "—", "所属行业名称"],
      ["report_cycle", "VARCHAR(16)", "DEFAULT '年报'", "—", "报告披露周期"],
      ["status", "TINYINT", "NOT NULL DEFAULT 1", "—", "1 正常 / 0 停用"],
      ["created_at", "DATETIME", "DEFAULT CURRENT_TIMESTAMP", "—", "创建时间"],
    ] },
  { title: "财务报告主表（financial_report）", desc: "统一保存三大报表的报告日期、期间、口径、来源文件与归档状态；长表模型的报告头。",
    fields: [
      ["report_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "报告主键"],
      ["company_id", "BIGINT", "NOT NULL", "FK", "公司主键，关联 company_info"],
      ["report_date", "DATE", "NOT NULL", "—", "报告截止日期"],
      ["report_year", "SMALLINT", "NOT NULL", "—", "报告年度"],
      ["report_type", "VARCHAR(16)", "NOT NULL", "—", "期间：Q1/H1/Q3/ANNUAL"],
      ["statement_type", "VARCHAR(8)", "NOT NULL", "—", "BS/IS/CF"],
      ["report_scope", "VARCHAR(16)", "DEFAULT 'UNKNOWN'", "—", "口径：合并/母公司"],
      ["value_basis", "VARCHAR(16)", "NOT NULL", "—", "POINT 时点 / CUMULATIVE 累计"],
      ["data_status", "TINYINT", "DEFAULT 0", "—", "0 草稿 / 1 已归档"],
    ] },
  { title: "报表科目定义表（statement_item_def）", desc: "维护三大报表标准行项目、层级、来源顺序和默认单位；空标题行也可定义。",
    fields: [
      ["item_def_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "科目定义主键"],
      ["statement_type", "VARCHAR(8)", "NOT NULL", "—", "适用报表：BS/IS/CF"],
      ["item_code", "VARCHAR(40)", "NOT NULL, UNIQUE", "—", "标准科目编码"],
      ["item_name", "VARCHAR(128)", "NOT NULL", "—", "标准科目名称"],
      ["parent_code", "VARCHAR(40)", "DEFAULT NULL", "—", "父级科目编码"],
      ["item_level", "TINYINT", "DEFAULT 1", "—", "科目层级"],
      ["value_semantics", "VARCHAR(16)", "NOT NULL", "—", "AMOUNT 金额 / PER_SHARE 每股"],
      ["is_section", "TINYINT", "DEFAULT 0", "—", "是否空标题行"],
      ["is_total", "TINYINT", "DEFAULT 0", "—", "是否合计或净额行"],
    ] },
  { title: "财务报表科目明细表（report_item）", desc: "按报告和科目保存长表事实数据；金额空值不填 0，并保留来源行列和质量状态。",
    fields: [
      ["item_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "科目明细主键"],
      ["report_id", "BIGINT", "NOT NULL", "FK", "关联报告，关联 financial_report"],
      ["item_def_id", "BIGINT", "NOT NULL", "FK", "标准科目定义"],
      ["item_code", "VARCHAR(40)", "NOT NULL", "—", "科目编码快照"],
      ["amount", "DECIMAL(20,4)", "DEFAULT NULL", "—", "原始金额，空白保持 NULL"],
      ["unit", "VARCHAR(16)", "DEFAULT '元'", "—", "金额单位或元/股"],
      ["source_row_no", "INT", "NOT NULL", "—", "源文件行号"],
      ["quality_status", "VARCHAR(16)", "DEFAULT 'VALID'", "—", "VALID/EMPTY/INVALID/WARNING"],
    ] },
  { title: "财务指标数据表（financial_indicator）", desc: "保存按统一公式计算的期间指标，支持看板、趋势、评分和 AI 引用。",
    fields: [
      ["indicator_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "指标主键"],
      ["company_id", "BIGINT", "NOT NULL", "FK", "公司主键"],
      ["report_date", "DATE", "NOT NULL", "—", "指标对应报告日期"],
      ["indicator_code", "VARCHAR(40)", "NOT NULL", "—", "指标编码"],
      ["indicator_value", "DECIMAL(20,6)", "DEFAULT NULL", "—", "指标值，无法计算为 NULL"],
      ["unit", "VARCHAR(16)", "DEFAULT NULL", "—", "%、倍、次等"],
      ["calc_formula", "VARCHAR(500)", "DEFAULT NULL", "—", "计算公式与口径"],
      ["calc_status", "VARCHAR(16)", "DEFAULT 'SUCCESS'", "—", "SUCCESS/FAILED"],
    ] },
  { title: "分析任务表（analysis_task）", desc: "统一管理分析任务的排队、执行、失败重试与取消状态。",
    fields: [
      ["task_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "任务主键"],
      ["user_id", "BIGINT", "NOT NULL", "FK", "发起人，关联 sys_user"],
      ["company_id", "BIGINT", "NOT NULL", "FK", "分析公司"],
      ["task_type", "VARCHAR(32)", "NOT NULL", "—", "CUSTOM/PROFITABILITY/OVERALL/COMPARE/SCORE"],
      ["engine_type", "VARCHAR(16)", "DEFAULT 'SQL'", "—", "执行引擎：SQL/HADOOP"],
      ["status", "VARCHAR(16)", "DEFAULT 'DRAFT'", "—", "DRAFT/QUEUED/RUNNING/SUCCESS/FAILED"],
      ["progress", "DECIMAL(5,2)", "DEFAULT 0", "—", "执行进度百分比"],
      ["retry_count", "INT", "DEFAULT 0", "—", "已重试次数"],
    ] },
  { title: "智能助手会话表（chat_session）", desc: "保存用户对话上下文、数据范围和是否加入历史会话的标记。",
    fields: [
      ["session_id", "BIGINT", "NOT NULL, AUTO_INCREMENT", "PK", "会话主键"],
      ["user_id", "BIGINT", "NOT NULL", "FK", "所属用户"],
      ["company_id", "BIGINT", "DEFAULT NULL", "FK", "默认数据公司"],
      ["title", "VARCHAR(128)", "NOT NULL", "—", "会话标题"],
      ["year_start", "SMALLINT", "DEFAULT NULL", "—", "数据起始年度"],
      ["is_saved", "TINYINT", "DEFAULT 0", "—", "是否保存到历史会话"],
      ["message_count", "INT", "DEFAULT 0", "—", "消息轮次统计"],
      ["last_message_at", "DATETIME", "DEFAULT NULL", "—", "最近消息时间"],
    ] },
];

// ============ 构建文档 ============
const children = [];

// 封面
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 600, after: 160 }, children: [r("密级：内部", { size: 22 })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [r("文档编号：DDS-02", { size: 22 })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [r("项目名称：基于 AI 智能体的上市公司财务分析系统", { size: 22 })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [r("项目编号：FIN-AI-2026", { size: 22 })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 800, after: 200 }, children: [r("基于 AI 智能体的上市公司财务分析系统", { bold: true, size: 40, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 600 }, children: [r("概要设计说明书", { bold: true, size: 36, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [r("版本：V1.0", { size: 22 })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [r("2026-11-27", { size: 22 })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [r("创新实践基地", { size: 22 })] }));
children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [r("(版权所有，翻版必究)", { size: 18 })] }));
children.push(new Paragraph({ children: [new PageBreak()] }));

// 文件修改控制
children.push(h1("文件修改控制"));
children.push(table(["修改编号", "版本", "修改条款及内容", "修改日期"], [1200, 1200, 4600, 2026], [
  ["1", "V1.0", "初始版本，基于数据库设计成果逆向整理，并扩充接口/数据与各模块细节", "2026-11-27"],
  ["", "", "", ""],
  ["", "", "", ""],
], 19));
children.push(new Paragraph({ children: [new PageBreak()] }));

// ============ 目 录 ============
children.push(h1("目  录"));
const toc1 = (t) => new Paragraph({ spacing: { after: 80 }, children: [r(t, { bold: true, size: 22 })] });
const toc2 = (t) => new Paragraph({ indent: { left: 360 }, spacing: { after: 50 }, children: [r(t, { size: 21 })] });
const toc3 = (t) => new Paragraph({ indent: { left: 720 }, spacing: { after: 50 }, children: [r(t, { size: 21 })] });
children.push(toc1("1  文档概述"));
children.push(toc2("1.1  文档目的和范围"));
children.push(toc2("1.2  术语/缩略语"));
children.push(toc2("1.3  参考文档"));
children.push(toc1("2  系统结构图"));
children.push(toc1("3  模块详细概述"));
for (const m of MODULES) {
  children.push(toc2(`3.${m.fig}  ${m.name}模块`));
  children.push(toc3(`3.${m.fig}.1  ${m.name}模块功能定义`));
  children.push(toc3(`3.${m.fig}.2  ${m.name}模块模块结构`));
  children.push(toc3(`3.${m.fig}.3  ${m.name}模块类图`));
}
children.push(toc1("4  数据库设计"));
children.push(toc2("4.1  数据库引擎概述"));
children.push(toc2("4.2  命名规范"));
children.push(toc2("4.3  实体关系与关联设计"));
children.push(toc2("4.4  数据表清单"));
children.push(toc2("4.5  数据表详细设计"));
children.push(toc2("4.6  状态机、索引与外键汇总"));
children.push(toc2("4.7  建库建表 SQL"));
children.push(toc1("5  接口设计"));
children.push(toc2("5.1  全局变量"));
children.push(toc2("5.2  模块间接口函数设计"));
for (const m of MODULES) {
  children.push(toc3(`5.2.${m.fig}  ${m.name}模块`));
}
children.push(new Paragraph({ children: [new PageBreak()] }));

// ============ 第1章 文档概述 ============
children.push(h1("1  文档概述"));
children.push(h2("1.1  文档目的和范围"));
children.push(p("编写目的：本说明书旨在对《基于 AI 智能体的上市公司财务分析系统》的总体架构、功能模块划分、数据库设计与接口设计进行归纳与说明，作为后续开发、评审与维护的统一依据。"));
children.push(p("项目背景：本系统用于对上市公司三大财务报表（资产负债表、利润表、现金流量表）进行导入、质量校验、财务指标计算与智能分析，支持 AI 对话式问答、多公司对比、分析报告导出与预警通知。系统后端采用 Spring Boot + MyBatis + MySQL，前端采用 Vue3 + Vite + Element Plus，前后端分离部署，并集成 AI 大模型提供智能问答与结论生成。"));
children.push(p("文档范围：本说明书覆盖系统总体架构、八大功能模块、数据库表结构及对外接口的设计说明；不包含逐函数实现细节、前端页面级交互细节与部署运维手册。"));
children.push(p("核心功能概述：系统围绕“导入——校验——分析——问答”主线，划分为八个功能模块——用户与认证、公司档案管理、报表导入与校验、指标计算与预警、智能分析、对比分析、智能对话助手、后台管理与消息通知。各模块的功能定义、模块结构与类图详见第 3 章，接口函数明细详见第 5 章。"));
children.push(p("文档组织：本文档严格依据概要设计模板的章节顺序与详细程度要求组织，共五章：第 1 章文档概述、第 2 章系统结构图、第 3 章模块详细概述、第 4 章数据库设计、第 5 章接口设计；建库建表 SQL 以独立脚本文件随附。"));

children.push(h2("1.2  术语/缩略语"));
children.push(table(["序号", "术语/缩略语", "说明"], [700, 2400, 5926], [
  ["1", "财务报表（BS/IS/CF）", "资产负债表（Balance Sheet）/ 利润表（Income Statement）/ 现金流量表（Cash Flow）"],
  ["2", "长表模型", "每张报表的一行一科目作为一条事实记录存储（report_item），替代宽表"],
  ["3", "口径（scope）", "UNKNOWN / CONSOLIDATED（合并）/ PARENT（母公司）"],
  ["4", "财务指标（indicator）", "由报表科目按统一公式计算的比率或增长率，如毛利率、ROE"],
  ["5", "统一响应（Result）", "后端统一返回结构 {code, message, data}"],
  ["6", "持久层（MyBatis）", "数据库访问框架，配合 Mapper 接口与 XML"],
  ["7", "拦截器（Interceptor）", "Spring MVC 拦截器，统一完成登录态校验与角色鉴权"],
  ["8", "状态机（Status FSM）", "import_batch.status / analysis_task.status 的生命周期状态流转规则"],
], 19));

children.push(h2("1.3  参考文档"));
children.push(table(["序号", "文档名", "作者", "时间", "版本"], [700, 4400, 1400, 1300, 1226], [
  ["1", "需求规格说明书", "开发组", "2026-11", "V1.0"],
  ["2", "基于AI智能体的上市公司财务分析系统_数据库设计说明书.xlsx", "开发组", "2026-11", "V1.0"],
  ["3", "基于AI智能体的上市公司财务分析系统_MySQL8.sql", "开发组", "2026-11", "V1.0"],
  ["4", "Spring Boot 官方文档", "Pivotal", "—", "3.x"],
  ["5", "MySQL 参考手册", "Oracle", "—", "8.0"],
], 19));
children.push(new Paragraph({ children: [new PageBreak()] }));

// ============ 第2章 系统结构图 ============
children.push(h1("2  系统结构图"));
children.push(p("模块概述的目的是让设计者对模块的功能和模块的位置有一个概括的了解。系统采用前后端分离架构：前端负责页面与交互，后端提供 RESTful 接口。后端按职责划分为用户与认证、公司档案管理、报表导入与校验、指标计算与预警、智能分析、对比分析、智能对话助手、后台管理与消息通知共八个模块。"));
children.push(img(path.join(FIG, "fig_system.png"), 550, 385));
children.push(caption("图 2-1 系统结构图"));
children.push(p("表现层（前端）：Vue3 + Vite + Element Plus + ECharts，通过 Axios 调用后端接口。"));
children.push(p("控制层（Controller）：Spring MVC，按业务前缀划分路由：/api/auth、/api/user、/api/companies、/api/import、/api/reports、/api/indicators、/api/alerts、/api/analysis、/api/comparisons、/api/chat、/api/admin、/api/notifications、/api/system。"));
children.push(p("业务层（Service）：Service 接口 + ServiceImpl 实现，封装核心业务逻辑、状态机、指标公式与校验规则。"));
children.push(p("持久层（Mapper）：MyBatis Mapper + XML，访问 MySQL 8.0（utf8mb4 / InnoDB）。"));
children.push(p("横切：LoginInterceptor 统一鉴权与角色校验；TokenProvider 承担 JWT HMAC-SHA256 签名与校验；GlobalExceptionHandler 包装业务错误为统一响应；PasswordEncoder 提供 BCrypt 加盐哈希；AIGateway 封装大模型调用；SysLog 记录关键操作审计。"));
children.push(new Paragraph({ children: [new PageBreak()] }));

// ============ 第3章 模块详细概述 ============
children.push(h1("3  模块详细概述"));
children.push(p("模块总体说明：系统共包含八个后端模块，按职责与使用场景划分，模块间通过统一响应结构（Result）与共享实体（Entity）解耦，状态变更统一写入审计日志表（sys_log）。下文按模块说明其功能定义、模块结构与类图；各模块接口函数的逐项明细详见第 5 章“接口设计”。"));

for (const m of MODULES) {
  children.push(h2(`3.${m.fig}  ${m.name}模块`));
  children.push(h3(`3.${m.fig}.1  ${m.name}模块功能定义`));
  children.push(table(["序号", "功能点", "功能点详细说明"], [700, 1800, 6526],
    m.funcs.map((f, i) => [String(i + 1), f[0], f[1]]), 19));

  children.push(h3(`3.${m.fig}.2  ${m.name}模块模块结构`));
  children.push(img(path.join(FIG, `fig_mod${m.fig}_struct.png`), 560, 276));
  children.push(caption(`图 3-${m.fig * 2 - 1}  ${m.name}模块结构图`));
  children.push(table(["组件（包路径）", "职责说明"], [3400, 5626],
    m.components.map(c => [c[0], c[1]]), 19));

  children.push(h3(`3.${m.fig}.3  ${m.name}模块类图`));
  children.push(img(path.join(FIG, `fig_mod${m.fig}_class.png`), 560, 267));
  children.push(caption(`图 3-${m.fig * 2}  ${m.name}模块类图`));
  children.push(new Paragraph({ spacing: { after: 60 }, children: [r(`表 3-${m.fig}  ${m.name}模块接口说明`, { bold: true, size: 20 })] }));
  children.push(table(["序号", "模块名称", "接口函数", "函数说明"], [700, 1600, 2900, 3826],
    m.apiShort.map((a, i) => [String(i + 1), `${m.name}模块`, a[0], a[1]]), 19));
}
children.push(new Paragraph({ children: [new PageBreak()] }));

// ============ 第4章 数据库设计 ============
children.push(h1("4  数据库设计"));
children.push(p("本章描述数据库设计，涵盖数据库引擎、命名规范、实体关系、数据表结构与建库脚本。系统实体关系模型见【图 4-1】（§4.3 实体关系与关联设计），建库建表 SQL 见 §4.7，逐表字段细节见 §4.5。"));

children.push(h2("4.1  数据库引擎概述"));
children.push(p("系统采用 MySQL 8.0 关系型数据库，配合 MyBatis 作为持久层框架；事务由 Spring 声明式事务（@Transactional）管理。全库统一使用字符集 utf8mb4、排序规则 utf8mb4_unicode_ci，存储引擎为 InnoDB，以支持外键约束、行级锁与级联操作。每张表均建立主键与必要的索引，并补充 CHECK 检查约束，以支撑报表查询、指标计算与校验追溯等高频场景。"));

children.push(h2("4.2  命名规范"));
children.push(p("为保证数据库结构清晰、统一且可直接指导开发，全库遵循以下命名与建表约定："));
children.push(table(["规范项", "约定", "说明"], [1600, 2600, 4826], [
  ["数据库名", "全小写", "financial_analysis，全小写"],
  ["表名", "snake_case 小写名词", "如 sys_user / company_info / financial_report；多词间用下划线连接"],
  ["字段名", "snake_case", "全小写，单词间下划线；如 created_at、report_year"],
  ["主键", "<业务>_id", "各表以业务名 + _id 的 BIGINT 自增主键（如 user_id、company_id、report_id）；字典表 sys_role 以 role_code 字符串主键"],
  ["外键", "<主表单数>_id", "引用主表主键，如 company_id、report_id、item_def_id、operator_id"],
  ["时间字段", "created_at / updated_at", "DATETIME 且默认 CURRENT_TIMESTAMP，updated_at 随更新自动刷新"],
  ["枚举/状态", "大写英文常量", "如 DRAFT/PENDING/SUCCESS，以 VARCHAR 存储并配 CHECK 约束"],
  ["唯一索引", "uk_<字段>", "如 uk_sys_user_username、uk_company_stock_code"],
  ["普通索引", "idx_<字段>", "如 idx_report_company_year、idx_indicator_trend"],
  ["检查约束", "chk_<表>_<规则>", "如 chk_financial_report_type、chk_import_batch_rows"],
  ["字符集/引擎", "utf8mb4 / InnoDB", "全库统一，并为每张表与字段补充 COMMENT 中文注释"],
], 19));

children.push(h2("4.3  实体关系与关联设计"));
children.push(p("系统共设计 29 张数据表，核心实体为系统用户（sys_user）、公司（company_info）、财务报告（financial_report）、报表科目定义（statement_item_def）、报表明细（report_item）、财务指标（financial_indicator）等。下表逐条标注核心表之间的主外键与关联关系："));
children.push(table(["序号", "主表", "从表", "外键字段", "关联类型", "级联规则"], [700, 2200, 2500, 2000, 900, 726],
  relations.map((x, i) => [String(i + 1), x[0], x[1], x[2], x[3], x[4]]), 17));
children.push(p("下图（图 4-1）为系统实体关系图（E-R 图），直观展示核心实体的属性、主键（PK）、外键（FK）及其相互间的基数关系（1:N）与级联删除策略；完整版含 29 表 52 关系的 ER 图见随附文件，实体属性与关联细节另见 §4.5 数据表详细设计。"));
children.push(img(ER_CORE, 560, 336));
children.push(caption("图 4-1 系统实体关系图（E-R 图，财务核心版）"));

children.push(h2("4.4  数据表清单"));
children.push(p("各数据表按业务域归类如下："));
children.push(table(["业务域", "表数量", "包含的表"], [1600, 900, 6526],
  tableList.map(x => [x[0], x[1], x[2]]), 17));

children.push(h2("4.5  数据表详细设计"));
for (const t of detailTables) {
  children.push(h3(t.title));
  children.push(p(t.desc));
  children.push(new Paragraph({ spacing: { after: 60 }, children: [r("表字段设计", { bold: true, size: 20 })] }));
  children.push(table(["字段", "类型", "约束", "键", "说明"], [1800, 1600, 2200, 500, 2926],
    t.fields.map(f => [f[0], f[1], f[2], f[3], f[4]]), 17));
}

children.push(h2("4.6  状态机、索引与外键汇总"));
children.push(p("状态机：import_batch.status 为 PENDING → PARSING → PARTIAL_SUCCESS / SUCCESS / FAILED；analysis_task.status 为 DRAFT → QUEUED → RUNNING → SUCCESS / FAILED / CANCELLED；indicator_alert.alert_status 为 PENDING → ACKNOWLEDGED → RESOLVED；financial_report.data_status 为 0 草稿 / 1 已归档。"));
children.push(p("索引汇总：financial_report(company_id, report_year, statement_type)；report_item(report_id, item_def_id 唯一)、(item_code, report_year)；financial_indicator(company_id, indicator_code, report_date, report_scope 唯一)、(company_id, indicator_code, report_type, report_date)；sys_log(user_id, created_at)；notification(user_id, is_read, created_at)。"));
children.push(p("外键汇总：报告明细、指标、会话等随主表级联删除（CASCADE）；公司、科目定义等被引用时限制删除（RESTRICT）；操作人、处理人等引用用户时置空（SET NULL）。"));

children.push(h2("4.7  建库建表 SQL"));
children.push(p("完整、可直接执行的脚本见随附文件《基于AI智能体的上市公司财务分析系统_MySQL8.sql》，包含 CREATE DATABASE、29 张表的 CREATE TABLE（含字段注释、主键、外键、唯一约束、检查约束、索引）以及 254 个标准报表行项目、基础角色、指标公式字典、评分权重、预警阈值的初始化 INSERT。执行方式："));
children.push(p("mysql -h 127.0.0.1 -P 3306 -u root -p < 基于AI智能体的上市公司财务分析系统_MySQL8.sql"));
children.push(new Paragraph({ children: [new PageBreak()] }));

// ============ 第5章 接口设计 ============
children.push(h1("5  接口设计"));
children.push(h2("5.1  全局变量"));
children.push(p("本项目为前后端分离架构，后端无跨模块共享的可变全局变量；前端以组件局部状态管理交互。统一的配置以配置文件（application.yml）、常量类（Constants）与系统参数表（sys_param）形式集中管理，示例如下："));
children.push(table(["常量/参数", "取值", "说明"], [2400, 2000, 4626], [
  ["MAX_PAGE_SIZE", "100", "分页单页条数上限，防止 size 过大引发大查询"],
  ["import.max_rows", "100000", "单次导入最大行数，超过即拒绝"],
  ["report.year.min / max", "2005 / 2027", "导入界面可选年度范围"],
  ["session.timeout_minutes", "30", "登录会话空闲超时时间"],
  ["score.weight.*", "0.25/0.20/0.15/0.25/0.15", "偿债/营运/成长/盈利/现金流评分权重，合计 1.00"],
  ["alert.debt_ratio.max", "70", "资产负债率预警上限（%）"],
  ["alert.ar_turnover_yoy.min", "-20", "应收周转同比降幅阈值（%）"],
  ["alert.net_cash_ratio.min", "1", "净现比预警下限"],
], 19));

children.push(h2("5.2  模块间接口函数设计"));
children.push(p("以下按模块列出本系统全部对外接口函数的详细信息。统一请求前缀为 /api；统一返回结构为 Result<T> = { code, message, data }，code=0 表示成功。参数 I/O 中 in 为入参、out 为出参。"));

for (const m of MODULES) {
  children.push(h3(`5.2.${m.fig}  ${m.name}模块`));
  children.push(table(["函数名", "接口路径", "功能概要", "参数", "返回值", "详细说明", "注意事项"],
    [900, 1500, 1000, 1450, 1400, 1600, 1176],
    m.apiDetail.map(x => [x[0], x[1], x[2], x[3], x[4], x[5], x[6]]), 15));
}

// ============ 修订说明 ============
children.push(h1("修订说明"));
children.push(p("本说明书 V1.0 为初始版本，依据数据库设计成果（29 张表、52 条外键关系、3 个查询视图）逆向整理，并扩充八大功能模块的接口设计、类图与数据库详细设计。"));

// 页脚
const footer = new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER, children: [r("第 "), new TextRun({ children: [PageNumber.CURRENT], font: FONT }), r(" 页")] })] });

const doc = new Document({
  styles: {
    default: { document: { run: { font: FONT, size: 21 } } },
    paragraphStyles: [
      { id: "Heading1", name: "Heading 1", basedOn: "Normal", next: "Normal", quickFormat: true, run: { size: 30, bold: true, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } }, paragraph: { spacing: { before: 240, after: 120 }, outlineLevel: 0 } },
      { id: "Heading2", name: "Heading 2", basedOn: "Normal", next: "Normal", quickFormat: true, run: { size: 26, bold: true, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } }, paragraph: { spacing: { before: 180, after: 100 }, outlineLevel: 1 } },
      { id: "Heading3", name: "Heading 3", basedOn: "Normal", next: "Normal", quickFormat: true, run: { size: 23, bold: true, font: { ascii: "Arial", eastAsia: "黑体", hAnsi: "Arial" } }, paragraph: { spacing: { before: 140, after: 80 }, outlineLevel: 2 } },
    ],
  },
  sections: [{
    properties: { page: { size: { width: 11906, height: 16838 }, margin: { top: 1440, right: 1440, bottom: 1440, left: 1440 } } },
    footers: { default: footer },
    children,
  }],
});

Packer.toBuffer(doc).then(buf => {
  const out = path.join(__dirname, "..", "基于AI智能体的上市公司财务分析系统_概要设计说明书.docx");
  fs.writeFileSync(out, buf);
  console.log("OK -> " + out);
});
