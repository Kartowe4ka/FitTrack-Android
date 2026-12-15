@echo off
setlocal
set "TARGET=%~dp0gradle\wrapper\gradle-wrapper.jar"
if exist "%TARGET%" (
  echo Gradle wrapper JAR already installed.
  exit /b 0
)
set "SOURCE=C:\Android\StudentApp\gradle\wrapper\gradle-wrapper.jar"
if not exist "%SOURCE%" (
  echo Gradle wrapper JAR was not found in %SOURCE%
  echo Please copy the original gradle-wrapper.jar from your StudentApp project to:
  echo %TARGET%
  pause
  exit /b 1
)
copy /Y "%SOURCE%" "%TARGET%"
if errorlevel 1 exit /b 1
echo Original Gradle wrapper JAR copied successfully.
pause
