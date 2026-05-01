@echo off
setlocal
if exist out rmdir /s /q out
mkdir out
javac -d out src\proofvault\*.java src\proofvault\model\*.java src\proofvault\service\*.java src\proofvault\ui\*.java
if errorlevel 1 exit /b 1
echo Build complete.
