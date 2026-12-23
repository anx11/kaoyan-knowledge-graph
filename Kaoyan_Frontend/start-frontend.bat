@echo off
chcp 65001 > nul
title 考研知识图谱 - 前端服务

echo ========================================
echo    考研知识图谱 - 前端启动中...
echo ========================================
echo.

cd /d "%~dp0kaoyan-web"

:: 检查 Node.js
where node >nul 2>nul
if %errorlevel% neq 0 (
    echo [错误] 未检测到 Node.js，请先安装 Node.js
    pause
    exit /b 1
)

:: 检查 npm
where npm >nul 2>nul
if %errorlevel% neq 0 (
    echo [错误] 未检测到 npm
    pause
    exit /b 1
)

:: 检查端口 5173
netstat -ano | findstr ":5173" >nul
if %errorlevel% equ 0 (
    echo [警告] 端口 5173 已被占用，前端可能已在运行
    echo.
)

:: 检查 node_modules
if not exist "node_modules" (
    echo [信息] 检测到首次运行，正在安装依赖...
    echo.
    call npm install
    echo.
)

echo [信息] 正在启动前端服务...
echo [信息] 启动完成后访问: http://localhost:5173
echo [信息] 按 Ctrl+C 可停止服务
echo.
echo ========================================
echo.

npm run dev

pause
