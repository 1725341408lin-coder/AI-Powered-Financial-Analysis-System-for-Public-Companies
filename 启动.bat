@echo off
title 财务分析系统
cd /d "%~dp0"
set "ROOT=%~dp0"
set "BACKEND=%ROOT%05_源代码\backend"
set "SAMPLEDATA=%ROOT%04_数据样例\示例数据.sql"

:MENU
cls
echo ============================================================
echo               基于 AI 智能体的上市公司财务分析系统
echo ============================================================
echo.
echo   1. 启动系统（Docker，推荐）
echo   2. 停止系统
echo   3. 导入示例数据（93 份报表 / 465 项指标）
echo   4. 原生模式启动（可用 Excel 直接打开报表）
echo   5. 查看后端日志
echo   6. 打开使用说明
echo   0. 退出
echo.
echo ============================================================
set "CHOICE="
set /p CHOICE=请输入序号并回车：
if "%CHOICE%"=="1" goto START
if "%CHOICE%"=="2" goto STOP
if "%CHOICE%"=="3" goto DATA
if "%CHOICE%"=="4" goto NATIVE
if "%CHOICE%"=="5" goto LOGS
if "%CHOICE%"=="6" goto README
if "%CHOICE%"=="0" exit /b 0
goto MENU

:START
call :CHECKDOCKER || goto MENU
cd /d "%BACKEND%"
if not exist ".env" (
    echo 首次运行，生成配置文件 .env ...
    copy ".env.example" ".env" >/dev/null
)
echo.
echo 正在构建并启动容器（首次需下载依赖，约 3-10 分钟）...
docker compose up -d --build
echo.
echo 等待服务就绪...
timeout /t 8 /nobreak >/dev/null
start "" http://localhost:8080
echo.
echo 启动完成，浏览器访问： http://localhost:8080
echo 若页面未打开，请手动访问该地址。
pause
goto MENU

:STOP
call :CHECKDOCKER || goto MENU
cd /d "%BACKEND%"
echo 正在停止容器...
docker compose down
echo 已停止（数据保留）。按任意键返回。
pause >/dev/null
goto MENU

:DATA
call :CHECKDOCKER || goto MENU
cd /d "%BACKEND%"
set "DBPWD=root123456"
if exist ".env" (
    for /f "usebackq tokens=2 delims==" %%a in (`findstr /b "DB_PASSWORD=" ".env"`) do set "DBPWD=%%a"
)
echo 正在导入示例数据（需要 MySQL 容器已启动）...
docker exec -i financial-mysql mysql -uroot -p%DBPWD% financial_analysis < "%SAMPLEDATA%"
if errorlevel 1 (
    echo.
    echo 导入失败：请先执行「1. 启动系统」，并确认 .env 中的 DB_PASSWORD 正确。
) else (
    echo.
    echo 导入完成：1 家公司、93 份报表、465 项指标。
)
pause
goto MENU

:NATIVE
call :CHECKDOCKER || goto MENU
cd /d "%BACKEND%"
if not exist "target\financial-analysis-backend-1.0.0.jar" (
    echo 未找到 jar，正在用 Maven 容器编译（首次较慢）...
    docker run --rm -v "%cd%":/app -w /app maven:3.9-eclipse-temurin-17 mvn -q -DskipTests package
    if errorlevel 1 (
        echo 编译失败，请改用「1. 启动系统」。
        pause
        goto MENU
    )
)
where java >/dev/null 2>&1
if errorlevel 1 (
    echo 本机未安装 Java，无法使用原生模式。请改用「1. 启动系统」。
    pause
    goto MENU
)
set "DBPWD=root123456"
if exist ".env" (
    for /f "usebackq tokens=2 delims==" %%a in (`findstr /b "DB_PASSWORD=" ".env"`) do set "DBPWD=%%a"
)
echo 正在停止后端容器以释放 8080 端口...
docker stop financial-backend >/dev/null 2>&1
if not exist uploads mkdir uploads
set DB_HOST=127.0.0.1
set DB_PORT=3306
set DB_USERNAME=root
set DB_PASSWORD=%DBPWD%
set UPLOAD_DIR=.\uploads
echo.
echo 正在以原生模式启动（关闭本窗口即停止服务）...
start "" http://localhost:8080
java -jar target\financial-analysis-backend-1.0.0.jar
pause
goto MENU

:LOGS
call :CHECKDOCKER || goto MENU
cd /d "%BACKEND%"
echo 按 Ctrl+C 退出日志查看
docker compose logs -f backend
pause
goto MENU

:README
if exist "%ROOT%使用说明.md" (
    start "" "%ROOT%使用说明.md"
) else (
    echo 未找到 使用说明.md
    pause
)
goto MENU

:CHECKDOCKER
docker info >/dev/null 2>&1
if errorlevel 1 (
    echo.
    echo [错误] Docker 未运行，请先启动 Docker Desktop，等待鲸鱼图标变为运行中。
    echo.
    pause
    exit /b 1
)
exit /b 0
