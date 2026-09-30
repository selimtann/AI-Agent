@echo off
setlocal
cd /d "%~dp0"
title AI Agent
echo.
echo AI Agent baslatiliyor...
echo Dashboard 8080 ve LM Studio 1234 portunda calisiyor olmali.
echo.
call mvnw.cmd spring-boot:run
if errorlevel 1 (
    echo.
    echo Ajan baslatilamadi. Yukaridaki hata mesajini kontrol edin.
    pause
)
endlocal
