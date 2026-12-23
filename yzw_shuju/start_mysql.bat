@echo off
chcp 65001 >nul
setlocal
if "%MYSQL_HOME%"=="" set "MYSQL_HOME=C:\Program Files\MySQL\MySQL Server 8.0"
if "%MYSQL_INI%"=="" set "MYSQL_INI=%MYSQL_HOME%\my.ini"
if "%MYSQL_DATA%"=="" set "MYSQL_DATA=%MYSQL_HOME%\data"

if not exist "%MYSQL_HOME%\bin\mysqld.exe" (
    echo [错误] 未找到 %MYSQL_HOME%\bin\mysqld.exe
    echo 请先设置环境变量 MYSQL_HOME 指向 MySQL 安装目录，例如:
    echo   set MYSQL_HOME=D:\mysql
    pause
    exit /b 1
)

if not exist "%MYSQL_INI%" (
    echo [错误] 未找到配置文件 %MYSQL_INI%
    echo 请设置环境变量 MYSQL_INI 指向 my.ini，或确认 MYSQL_HOME 正确
    pause
    exit /b 1
)

echo Starting MySQL from %MYSQL_HOME% ...
"%MYSQL_HOME%\bin\mysqld.exe" --defaults-file="%MYSQL_INI%" --datadir="%MYSQL_DATA%"
if %errorlevel%==0 (
    echo MySQL started successfully.
) else (
    echo MySQL may already be running or failed to start.
)
pause
