@echo off
setlocal
set "PROJECT_DIR=%~dp0"
set "JAVA_HOME=%PROJECT_DIR%.tools\jdk-21"

if not exist "%JAVA_HOME%\bin\java.exe" (
  echo Project-local JDK not found at "%JAVA_HOME%"
  exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"
mvn %*
