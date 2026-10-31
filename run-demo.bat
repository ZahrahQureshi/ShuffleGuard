@echo off
setlocal
cd /d "%~dp0"
call mvnw.cmd -q -DskipTests compile exec:java "-Dexec.mainClass=shuffleguard.Main" "-Dexec.args=--demo"
endlocal
