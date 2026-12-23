@echo off
cd /d D:\mysql\bin
echo Starting MySQL...
mysqld --defaults-file=D:\mysql\my.ini
if %errorlevel%==0 (
    echo MySQL started successfully.
) else (
    echo MySQL may already be running or failed to start.
)
pause
