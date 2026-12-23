@echo off
chcp 65001 > nul
title KaoyanKG Backend
cd /d %~dp0

where java >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERROR] Java not found
    pause
    exit /b 1
)

where mvn >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERROR] Maven not found
    pause
    exit /b 1
)

echo [INFO] Checking port 8080...

powershell -NoProfile -Command "Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue | ForEach-Object { Write-Host '[WARN] Killing PID:' $_.OwningProcess; Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }"

timeout /t 2 /nobreak >nul

echo [INFO] Starting backend...
mvn spring-boot:run
pause
