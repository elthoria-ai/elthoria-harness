@echo off
setlocal enabledelayedexpansion

REM Portable Windows launcher for the Elthoria MCP server (any-platform JVM distribution).
REM Reuses system Java or bootstraps Java 17 via JBang into %USERPROFILE%\.elthoria\runtime\jbang.

set "SCRIPT_DIR=%~dp0"
for %%I in ("%SCRIPT_DIR%..") do set "DIST_HOME=%%~fI"

set "ELTHORIA_HOME_DIR=%ELTHORIA_HOME%"
if "%ELTHORIA_HOME_DIR%"=="" set "ELTHORIA_HOME_DIR=%USERPROFILE%\.elthoria"

set "LAUNCHER_JAR=%ELTHORIA_SERVER_JAR%"
if "%LAUNCHER_JAR%"=="" set "LAUNCHER_JAR=%DIST_HOME%\lib\elthoria-mcp-server.jar"
if not exist "%LAUNCHER_JAR%" (
    echo error: Elthoria MCP server launcher JAR not found: %LAUNCHER_JAR% 1>&2
    exit /b 1
)

set "GAME_VER=%ELTHORIA_GAME_VERSION%"
if "%GAME_VER%"=="" set "GAME_VER=1.0-SNAPSHOT"
set "MAVEN_REPO=%MAVEN_REPO_LOCAL%"
if "%MAVEN_REPO%"=="" set "MAVEN_REPO=%USERPROFILE%\.m2\repository"

set "LIBS_DIR=%ELTHORIA_LIBS%"
if "%LIBS_DIR%"=="" set "LIBS_DIR=%DIST_HOME%\lib\deps"

set "HAS_TABLETOP_RUNTIME=0"
if exist "%LIBS_DIR%\elthoria-tabletop-runtime-*.jar" set "HAS_TABLETOP_RUNTIME=1"

set "APP_JAR=%ELTHORIA_APP_JAR%"
if "%APP_JAR%"=="" (
    if exist "%DIST_HOME%\lib\elthoria-app.jar" (
        set "APP_JAR=%DIST_HOME%\lib\elthoria-app.jar"
    ) else (
        set "APP_JAR=%MAVEN_REPO%\org\example\campaign-builder\%GAME_VER%\campaign-builder-%GAME_VER%.jar"
    )
)
if "%HAS_TABLETOP_RUNTIME%"=="0" if not exist "%APP_JAR%" (
    echo error: Elthoria game application artifact not found: %APP_JAR% 1>&2
    echo        Set ELTHORIA_APP_JAR or install org.example:campaign-builder:%GAME_VER% into %MAVEN_REPO%. 1>&2
    exit /b 1
)

set "JAVA_BIN="
if not "%ELTHORIA_JAVA%"=="" if exist "%ELTHORIA_JAVA%" set "JAVA_BIN=%ELTHORIA_JAVA%"
if "%JAVA_BIN%"=="" if not "%KOMPILE_JAVA%"=="" if exist "%KOMPILE_JAVA%" set "JAVA_BIN=%KOMPILE_JAVA%"
if "%JAVA_BIN%"=="" if not "%JAVA_HOME%"=="" if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
if "%JAVA_BIN%"=="" (
    where java >nul 2>nul
    if !errorlevel! equ 0 set "JAVA_BIN=java"
)
if "%JAVA_BIN%"=="" if exist "%USERPROFILE%\.jbang\currentjdk\bin\java.exe" set "JAVA_BIN=%USERPROFILE%\.jbang\currentjdk\bin\java.exe"
if "%JAVA_BIN%"=="" if exist "%USERPROFILE%\.jbang\cache\jdks\17\bin\java.exe" set "JAVA_BIN=%USERPROFILE%\.jbang\cache\jdks\17\bin\java.exe"
if "%JAVA_BIN%"=="" if exist "%ELTHORIA_HOME_DIR%\runtime\jbang\currentjdk\bin\java.exe" set "JAVA_BIN=%ELTHORIA_HOME_DIR%\runtime\jbang\currentjdk\bin\java.exe"
if "%JAVA_BIN%"=="" if exist "%ELTHORIA_HOME_DIR%\runtime\jbang\cache\jdks\17\bin\java.exe" set "JAVA_BIN=%ELTHORIA_HOME_DIR%\runtime\jbang\cache\jdks\17\bin\java.exe"
if "%JAVA_BIN%"=="" if not "%ELTHORIA_NO_AUTO_JAVA%"=="1" (
    set "JBANG_BIN="
    where jbang >nul 2>nul
    if !errorlevel! equ 0 set "JBANG_BIN=jbang"
    if "!JBANG_BIN!"=="" if exist "%USERPROFILE%\.jbang\bin\jbang.cmd" set "JBANG_BIN=%USERPROFILE%\.jbang\bin\jbang.cmd"
    if "!JBANG_BIN!"=="" if exist "%ELTHORIA_HOME_DIR%\runtime\jbang\bin\jbang.cmd" set "JBANG_BIN=%ELTHORIA_HOME_DIR%\runtime\jbang\bin\jbang.cmd"
    if not "!JBANG_BIN!"=="" (
        echo No Java runtime found - installing Java 17 via JBang... 1>&2
        call "!JBANG_BIN!" jdk install 17 1>&2
        for /f "usebackq delims=" %%J in (`call "!JBANG_BIN!" jdk home 17 2^>nul`) do (
            if exist "%%J\bin\java.exe" set "JAVA_BIN=%%J\bin\java.exe"
        )
    ) else (
        echo No Java runtime found - bootstrapping Java 17 via JBang into %ELTHORIA_HOME_DIR%\runtime\jbang... 1>&2
        powershell -NoProfile -ExecutionPolicy Bypass -Command "$env:JBANG_DIR='%ELTHORIA_HOME_DIR%\runtime\jbang'; $env:JBANG_DEFAULT_JAVA_VERSION='17'; iex \"& { $(iwr -useb https://ps.jbang.dev) } jdk install 17\"" 1>&2
        if exist "%ELTHORIA_HOME_DIR%\runtime\jbang\cache\jdks\17\bin\java.exe" set "JAVA_BIN=%ELTHORIA_HOME_DIR%\runtime\jbang\cache\jdks\17\bin\java.exe"
        if "!JAVA_BIN!"=="" if exist "%ELTHORIA_HOME_DIR%\runtime\jbang\currentjdk\bin\java.exe" set "JAVA_BIN=%ELTHORIA_HOME_DIR%\runtime\jbang\currentjdk\bin\java.exe"
    )
)
if "%JAVA_BIN%"=="" (
    echo error: no Java runtime found and automatic JBang JDK bootstrap failed. Install Java 17+, set JAVA_HOME, or install JBang. 1>&2
    exit /b 1
)

set "CP=%LAUNCHER_JAR%"
if exist "%LIBS_DIR%" set "CP=%CP%;%LIBS_DIR%\*"
if not "%APP_JAR%"=="" if exist "%APP_JAR%" set "CP=%CP%;%APP_JAR%"

"%JAVA_BIN%" -Dfile.encoding=UTF-8 -cp "%CP%" ai.elthoria.mcp.server.StandaloneMcpServerApplication %*
exit /b %errorlevel%
