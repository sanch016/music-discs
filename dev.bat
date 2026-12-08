@echo off
rem Starts Gradle with the JDK 8 that is bundled in .tools when it exists,
rem otherwise falls back to JAVA_HOME and the regular Gradle wrapper.
setlocal
set "PROJECT_DIR=%~dp0"
if exist "%PROJECT_DIR%.tools\jdk8\jdk8u514-b01\bin\java.exe" (
    set "JAVA_HOME=%PROJECT_DIR%.tools\jdk8\jdk8u514-b01"
)
if exist "%PROJECT_DIR%.tools\gradle-dist\gradle-4.10.2\bin\gradle.bat" (
    call "%PROJECT_DIR%.tools\gradle-dist\gradle-4.10.2\bin\gradle.bat" %*
) else (
    call "%PROJECT_DIR%gradlew.bat" %*
)
endlocal
