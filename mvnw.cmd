@echo off
setlocal EnableDelayedExpansion

rem ShuffleGuard Maven Wrapper
rem Downloads Apache Maven 3.9.6 on first run, then delegates all args to mvn.

set MAVEN_VERSION=3.9.6
set MAVEN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%
set MAVEN_ZIP_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip

if exist "%MAVEN_HOME%\bin\mvn.cmd" goto :run

echo [mvnw] Maven %MAVEN_VERSION% not found. Downloading...
powershell -NoProfile -Command ^
  "[Net.ServicePointManager]::SecurityProtocol = 'Tls12';" ^
  "Invoke-WebRequest -Uri '%MAVEN_ZIP_URL%' -OutFile '%TEMP%\mvn-dist.zip'"
if errorlevel 1 (
    echo [mvnw] Download failed. Install Maven 3.9.6 manually and add to PATH.
    exit /b 1
)
echo [mvnw] Extracting Maven...
powershell -NoProfile -Command ^
  "Expand-Archive -Path '%TEMP%\mvn-dist.zip'" ^
  " -DestinationPath '%USERPROFILE%\.m2\wrapper\dists' -Force"
del "%TEMP%\mvn-dist.zip" 2>nul
echo [mvnw] Maven %MAVEN_VERSION% is ready.

:run
"%MAVEN_HOME%\bin\mvn.cmd" %*
