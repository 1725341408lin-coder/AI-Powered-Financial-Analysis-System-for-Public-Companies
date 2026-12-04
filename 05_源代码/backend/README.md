# 财务分析系统 · 后端与前端源码

> 部署与使用请先看仓库根目录的 **`使用说明.md`**（双击根目录 `启动.bat` 即可运行）。
> 代码结构与模块分工见 **[MODULES.md](MODULES.md)**。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.3（Java 17）+ MyBatis + MySQL 8 |
| 鉴权 | JWT（HMAC） + BCrypt |
| 文件解析 | Apache POI（xlsx / xls）+ 制表符文本 |
| 前端 | Vue 3 + Element Plus + marked + DOMPurify（全部本地化，无构建步骤） |
| 部署 | Docker Compose（MySQL + 后端两个容器） |

## 本目录内容

```
backend/
├── src/main/java/com/financial/analysis/
│   ├── common/     通用组件（Result / 异常 / 常量）
│   ├── security/   JWT、登录拦截器、用户上下文
│   ├── domain/     实体（由 gen_java.py 自动生成）
│   ├── mapper/     MyBatis 接口（自动生成）
│   └── module/     业务模块（auth / company / report / indicator / chat / ai / ...）
├── src/main/resources/
│   ├── application.yml
│   ├── mapper/*.xml   MyBatis XML（自动生成）
│   └── static/        前端页面与依赖
├── uploads/           导入的原始报表文件留存
├── init.sql           建库建表（容器首次启动自动执行）
├── docker-compose.yml / Dockerfile
└── pom.xml
```

## 本地开发

```bash
# 1. 起数据库
docker compose up -d mysql

# 2. 编译并运行
mvn -DskipTests package
java -jar target/financial-analysis-backend-1.0.0.jar

# 3. 访问 http://localhost:8080
```

- 后端改动：重新 `package` 后用 jar 运行，或 `docker compose up -d --build`
- 前端改动：改完 `static/` 下文件刷新浏览器即可；容器模式下需重建镜像（静态资源打进 jar）

## 表结构变更流程

1. 修改 `init.sql`（或 `02_设计文档/数据库设计成果/…MySQL8.sql`）
2. 运行 `python 02_设计文档/生成脚本/gen_java.py` 重新生成实体、Mapper、XML
3. 重建镜像

> `domain/`、`mapper/`、`resources/mapper/*.xml` 均为生成产物，**不要手改**。