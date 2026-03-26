@echo off
echo ====================================
echo  Spring Claude Chat 시작
echo ====================================

echo [1/2] Ollama 실행 확인 중...
curl -s http://localhost:11434 >nul 2>&1
if %errorlevel% neq 0 (
    echo Ollama 시작 중...
    start "" ollama serve
    timeout /t 3 /nobreak >nul
) else (
    echo Ollama 이미 실행 중
)

echo [2/2] Spring Boot 시작 중... (포트 9999)
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.8.101-hotspot
call mvn spring-boot:run

pause
