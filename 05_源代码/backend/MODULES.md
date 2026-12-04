# 财务分析系统 · 代码结构与合作分工

> 本文档说明代码如何按模块拆分、每个模块由谁负责、改动时的影响范围。
> 适用于多人并行开发与交接。

---

## 一、技术栈与运行方式

| 项 | 说明 |
|---|---|
| 后端 | Spring Boot 3.3 + MyBatis + MySQL 8 + JWT + BCrypt + Apache POI |
| 前端 | Vue 3（CDN 版）+ Element Plus + marked(Markdown) + DOMPurify，无构建步骤 |
| 部署 | `docker compose up -d --build`，MySQL 与后端各自一个容器 |
| 入口 | http://localhost:8080 |

启动脚本：

启动入口只有一个：仓库根目录的 **`启动.bat`**（菜单式）

| 菜单项 | 用途 |
|---|---|
| 1. 启动系统 | Docker 全容器启动（推荐，跨机器可移植） |
| 2. 停止系统 | 停止容器，数据保留 |
| 3. 导入示例数据 | 导入 93 份报表 / 465 项指标等演示数据 |
| 4. 原生模式启动 | 后端跑在 Windows 本机（「打开报表」可用 Excel 直接打开） |
| 5. 查看后端日志 | 排查问题 |
| 6. 打开使用说明 | 打开根目录 `使用说明.md` |

---

## 二、目录结构

```
（源码位于 实训/05_源代码/backend/，以下路径相对于该目录）
├── src/main/java/com/financial/analysis/
│   ├── FinancialAnalysisApplication.java   启动类
│   ├── common/          通用：Result / PageResult / ErrorCode / BusinessException / Constants / 全局异常
│   ├── security/        鉴权：TokenProvider(JWT) / LoginInterceptor / UserContext / WebConfig
│   ├── domain/          29+1 个实体（★由 gen_java.py 从 SQL 自动生成，勿手改）
│   ├── mapper/          Mapper 接口（★自动生成）
│   └── module/          业务模块（按功能分包，见下表）
│       ├── auth/            认证与用户
│       ├── company/         公司档案
│       ├── report/
│       │   ├── imports/     报表导入（解析 Excel → 落库）
│       │   └── view/        报表数据查看      ← 交接模块 A
│       ├── indicator/       指标计算 + 财务看板 ← 交接模块 B
│       ├── chat/            智能问答
│       ├── ai/              AI 网关与配置
│       ├── analysis/        智能分析（骨架）
│       ├── comparison/      对比分析（骨架）
│       ├── dashboard/       工作台统计
│       └── admin/           系统管理与通知
│
├── src/main/resources/
│   ├── application.yml      配置（数据源 / JWT / AI / 上传目录）
│   ├── mapper/*.xml         MyBatis XML（★自动生成）
│   └── static/              前端
│       ├── index.html       壳：登录页 + 主布局 + 左侧菜单（只放结构，不放业务逻辑）
│       ├── js/core.js       全局状态 AppStore / 请求封装 Api / 工具 H
│       ├── js/app.js        应用入口：登录态、菜单、挂载各页面组件
│       ├── js/pages/*.js    各页面模块（一页一文件）
│       └── vendor/          Vue / Element Plus / marked / DOMPurify（全部本地化，离线可用）
│
├── Dockerfile / docker-compose.yml / init.sql
├── gen_java.py          ★从 SQL 生成实体 + Mapper + XML
└── README.md / README_DOCKER.md / MODULES.md(本文)
```

---

## 三、模块分工

| # | 模块 | 后端 | 前端 | 负责人 |
|---|---|---|---|---|
| 1 | 认证与用户 | `module/auth/**` | `pages/dashboard.js`（登录在 `app.js`） | 原开发 |
| 2 | 公司档案 | `module/company/**` | `pages/company.js` | 原开发 |
| 3 | 报表导入 | `module/report/imports/**` | `pages/import.js` | 原开发 |
| 4 | **报表数据** | **`module/report/view/**`** | **`pages/reports.js`** | **交接人 A** |
| 5 | **财务看板** | **`module/indicator/**`** | **`pages/board.js`** | **交接人 B** |
| 6 | 智能问答 | `module/chat/**` + `module/ai/**` | `pages/chat.js` + `pages/ai.js` | 原开发 |
| 7 | 工作台 | `module/dashboard/**` | `pages/dashboard.js` | 原开发 |
| 8 | 系统管理 | `module/admin/**` | `pages/admin.js` | 原开发 |

---

## 四、交接模块 A：报表数据

### 4.1 文件清单（只碰这些）

| 类型 | 文件 |
|---|---|
| 后端控制器 | `module/report/view/controller/ReportController.java` |
| 前端页面 | `static/js/pages/reports.js` |
| 只读依赖 | `domain/FinancialReport.java`、`domain/ReportItem.java`、`mapper/*` |

### 4.2 接口契约

| 方法 | 路径 | 说明 | 返回 |
|---|---|---|---|
| GET | `/api/reports?companyId=&statementType=&reportYear=` | 报表列表，按日期倒序 | `List<FinancialReport>` |
| GET | `/api/reports/{id}/items` | 科目明细，按源文件行号排序 | `List<ReportItem>` |
| GET | `/api/reports/{id}/file` | 下载原始报表文件 | 文件流 |
| POST | `/api/reports/{id}/open` | 用系统默认程序打开（容器内降级为下载） | `{opened, message, downloadUrl}` |

### 4.3 数据模型要点

- `FinancialReport`：一条 = 某公司某期某张报表（BS/IS/CF）
  - `reportDate` 报告日期、`reportType` 期间(Q1/H1/Q3/ANNUAL)、`statementType` 报表类型
  - `dataStatus` 0 草稿 / 1 已归档、`sourceFilePath` 原始文件路径
- `ReportItem`：一条 = 报表中一个科目
  - `itemCode` 标准科目编码、`itemName` 名称、`amount` 金额（**空值保持 null，不是 0**）、`sourceRowNo` 源文件行号

### 4.4 可自由扩展（不影响他人）
新增筛选条件、导出 Excel、跨期对比视图、图表化展示等。

### 4.5 不要改
- `Result` 返回结构、`LoginInterceptor` 鉴权
- `domain/`、`mapper/`：由 `gen_java.py` 生成，改表结构请改 SQL 后重新生成

---

## 五、交接模块 B：财务看板

### 5.1 文件清单（只碰这些）

| 类型 | 文件 |
|---|---|
| 后端控制器 | `module/indicator/controller/IndicatorController.java` |
| 后端服务 | `module/indicator/service/IndicatorService.java` + `service/impl/IndicatorServiceImpl.java` |
| 前端页面 | `static/js/pages/board.js` |
| 只读依赖 | `domain/FinancialIndicator.java`、`domain/IndicatorAlert.java` |

### 5.2 接口契约

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/indicators?companyId=&reportDate=&indicatorCode=&reportType=` | 指标查询 |
| POST | `/api/indicators/calc?companyId=[&reportDate=]` | 触发计算（不传日期=全部期），返回计算条数 |
| GET | `/api/alerts?alertStatus=` | 预警列表 |
| PUT | `/api/alerts/{id}/status` | 确认/解决预警 |

### 5.3 指标口径（15 项）

现有公式集中在 `IndicatorServiceImpl#calcOnePeriod`，用 `sys_dict` 中 INDICATOR 类型的口径：

| 指标 | 公式 |
|---|---|
| 毛利率 | (营业收入-营业成本)/营业收入×100 |
| 净利率 | 净利润/营业收入×100 |
| 营业利润率 | 营业利润/营业收入×100 |
| ROA / ROE | 净利润/资产总计×100；归母净利润/归母权益×100 |
| 资产负债率 | 负债合计/资产总计×100 |
| 流动/速动比率 | 流动资产/流动负债；(流动资产-存货)/流动负债 |
| 三项周转率 | 营收或成本/对应资产 |
| 三项增长率 | (本期-上期)/|上期|×100 |
| 净现比 | 经营现金流净额/净利润 |

**注意**：分母为 0 或缺失时返回 `null`（零分母保护），不要写 0。

### 5.4 科目编码对照（计算指标时需要）

```
BS_002 货币资金   BS_009 应收账款   BS_022 存货     BS_026 流动资产合计
BS_054 资产总计   BS_088 流动负债合计 BS_100 负债合计  BS_111 归母权益  BS_113 所有者权益合计
IS_002 营业收入   IS_009 营业成本   IS_033 营业利润  IS_040 净利润    IS_041 归母净利润
CF_026 经营活动现金流量净额
```

### 5.5 可自由扩展
新增指标、阈值预警（写 `indicator_alert`）、多维看板、图表化展示。

### 5.6 不要改
- 导入流程（`module/report/imports/**`）；导入完成后会自动调用 `IndicatorService.calc`
- 若新增指标，请同时在 `sys_dict` 增加口径说明，保持数据可追溯

---

## 六、公共契约（所有人共同遵守）

1. **统一返回** `Result<T> = { code, message, data }`，`code=0` 成功；异常由 `GlobalExceptionHandler` 包装。
2. **鉴权**：`Authorization: Bearer <token>`，`LoginInterceptor` 校验后可用 `UserContext.getUserId()` 取当前用户。
3. **实体/Mapper 自动生成**：修改表结构 → 改 `05_源代码/backend/init.sql` 或 `02_设计文档/数据库设计成果/…MySQL8.sql` → 运行 `python 02_设计文档/生成脚本/gen_java.py`。**不要手改 domain/mapper/xml**。
4. **前端模块规范**：新增页面 = 在 `js/pages/` 加文件（导出 `window.PageXxx`），在 `index.html` 引入，在 `js/app.js` 注册组件，在 `index.html` 的 `#tpl-root` 增加 `<page-xxx v-if="store.page==='xxx'" />`。
5. **样式统一**：公共样式在 `index.html` 的 `<style>`；页面不要引入新的 CSS 框架。
6. **金额展示**：统一用 `H.formatAmount(v)`；**null 显示为 `-`，不要当 0 处理**。

---

## 七、本地开发流程

```bash
# 1. 启动依赖（MySQL）
docker compose up -d mysql

# 2. 编译运行后端
mvn -DskipTests package
java -jar target/financial-analysis-backend-1.0.0.jar

# 3. 浏览器 http://localhost:8080
```

前端无构建：改完 `static/` 下文件后**刷新浏览器**即可；若用 jar 运行需重新 `package`（静态资源打进 jar）。

---

## 八、测试数据

| 项 | 内容 |
|---|---|
| 公司 | 鞍钢股份有限公司（000898） |
| 报表 | 资产负债表 / 利润表 / 现金流量表，2019Q1 ~ 2026Q3 共 93 份 |
| 科目数据 | 5115 条 |
| 财务指标 | 465 条（31 期 × 15 项） |
| 测试账号 | `tester` / `123456` |
| AI 模型 | DeepSeek（`https://api.deepseek.com/v1`，模型 `deepseek-chat`），可在「AI 设置」修改 |