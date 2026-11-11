@echo off
setlocal EnableExtensions
cd /d "%~dp0"
title TechCore - Mod bauen

set "LOG=%~dp0build-log.txt"
set "GRADLE_VERSION=9.8.0"
set "TOOLS=%LOCALAPPDATA%\TechCoreBuildTools"
set "GRADLE_HOME=%TOOLS%\gradle-%GRADLE_VERSION%"
set "GRADLE_ZIP=%TOOLS%\gradle-%GRADLE_VERSION%-bin.zip"

echo TechCore - Mod bauen. Das kann beim ersten Mal einige Minuten dauern.
echo Das Protokoll steht in: %LOG%
echo.

call :bauen > "%LOG%" 2>&1
set "RESULT=%errorlevel%"

if "%RESULT%"=="0" goto gut
echo BUILD FEHLGESCHLAGEN. Siehe build-log.txt
goto ende

:gut
echo FERTIG. Die JAR liegt im Ordner READY-TO-COPY.

:ende
if /i not "%~1"=="auto" pause
exit /b %RESULT%


:bauen
echo === TechCore Build %DATE% %TIME% ===
rem Minecraft 26 braucht Java 25. Einmalig herunterladen (Eclipse Temurin), nur fuer den Build.
set "JDKDIR=%TOOLS%\jdk25"
if exist "%JDKDIR%\ok.txt" goto hatjdk
echo Lade Java 25 herunter ...
if not exist "%TOOLS%" mkdir "%TOOLS%"
if exist "%JDKDIR%" rmdir /s /q "%JDKDIR%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://api.adoptium.net/v3/binary/latest/25/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile '%TOOLS%\jdk25.zip'"
if errorlevel 1 goto keinedownload
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath '%TOOLS%\jdk25.zip' -DestinationPath '%JDKDIR%' -Force"
if errorlevel 1 goto keinentpacken
echo ok > "%JDKDIR%\ok.txt"
:hatjdk
for /d %%d in ("%JDKDIR%\jdk-*") do set "JAVA_HOME=%%d"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo JAVA_HOME=%JAVA_HOME%
java -version

if exist "%GRADLE_HOME%\bin\gradle.bat" goto hatgradle
echo Lade Gradle %GRADLE_VERSION% herunter ...
if not exist "%TOOLS%" mkdir "%TOOLS%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_ZIP%'"
if errorlevel 1 goto keinedownload
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath '%GRADLE_ZIP%' -DestinationPath '%TOOLS%' -Force"
if errorlevel 1 goto keinentpacken

:hatgradle
set "MODVER="
for /f "tokens=1,* delims==" %%a in ('findstr /b "mod_version=" gradle.properties') do set "MODVER=%%b"
echo Mod-Version: %MODVER%

call "%GRADLE_HOME%\bin\gradle.bat" --no-daemon --console=plain clean build
if errorlevel 1 goto buildfehler

set "JAR=build\libs\techcore-%MODVER%.jar"
if not exist "%JAR%" goto keinejar
if not exist "READY-TO-COPY" mkdir "READY-TO-COPY"
copy /y "%JAR%" "READY-TO-COPY\techcore-%MODVER%.jar"
echo === BUILD ERFOLGREICH ===
exit /b 0

:keinjava
echo FEHLER: Java wurde nicht gefunden. Du brauchst ein Java-JDK (21 oder neuer). Java 25 fuer Minecraft 26 laedt Gradle selbst.
exit /b 1

:keinedownload
echo FEHLER: Gradle konnte nicht heruntergeladen werden. Internet pruefen.
exit /b 1

:keinentpacken
echo FEHLER: Das Gradle-ZIP konnte nicht entpackt werden.
exit /b 1

:buildfehler
echo === BUILD FEHLGESCHLAGEN ===
exit /b 1

:keinejar
echo FEHLER: Der Build lief durch, aber die JAR fehlt: %JAR%
dir build\libs
exit /b 1
