@echo off
rem Runs Gradle with the JDK 21 bundled in .tools when it exists,
rem otherwise falls back to JAVA_HOME and the regular Gradle wrapper.
setlocal

for /d %%D in ("%~dp0.tools\jdk21\*") do (
    if exist "%%~fD\bin\java.exe" set "JAVA_HOME=%%~fD"
)

if not defined JAVA_HOME (
    echo JAVA_HOME is not set. Install JDK 21 or put it into .tools\jdk21.
    exit /b 1
)

call "%~dp0gradlew.bat" %*
endlocal
