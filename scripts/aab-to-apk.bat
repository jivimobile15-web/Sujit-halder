@echo off
setlocal enabledelayedexpansion

REM Drag and drop any .aab file onto this script, or place it in ..\aab-input\ and double-click.

set "SCRIPT_DIR=%~dp0"
set "ROOT_DIR=%SCRIPT_DIR%.."
set "AAB_PATH=%~1"

if "%AAB_PATH%"=="" (
    for %%F in ("%ROOT_DIR%\aab-input\*.aab") do (
        set "AAB_PATH=%%~fF"
        goto :found_aab
    )
)

:found_aab
if "%AAB_PATH%"=="" (
    echo [ERROR] No .aab file provided.
    echo Drag and drop your .aab file onto aab-to-apk.bat, or place it in the aab-input folder.
    pause
    exit /b 1
)

if not exist "%AAB_PATH%" (
    echo [ERROR] File not found: "%AAB_PATH%"
    pause
    exit /b 1
)

set "BUNDLETOOL_JAR=%TEMP%\bundletool-all-1.17.2.jar"
if not exist "%BUNDLETOOL_JAR%" (
    echo Downloading Google bundletool 1.17.2...
    curl -fSL "https://github.com/google/bundletool/releases/download/1.17.2/bundletool-all-1.17.2.jar" -o "%BUNDLETOOL_JAR%"
    if errorlevel 1 (
        echo [ERROR] Failed to download bundletool. Check internet connection.
        pause
        exit /b 1
    )
)

set "KEYSTORE_PATH=%ROOT_DIR%\debug.keystore"
if not exist "%KEYSTORE_PATH%" (
    set "KEYSTORE_PATH=%TEMP%\android-debug-converter.keystore"
    if not exist "!KEYSTORE_PATH!" (
        echo Creating debug keystore...
        keytool -genkeypair -v -keystore "!KEYSTORE_PATH!" -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US" >nul 2>&1
    )
)

for %%I in ("%AAB_PATH%") do (
    set "AAB_DIR=%%~dpI"
    set "AAB_NAME=%%~nI"
)

set "APKS_FILE=%TEMP%\%AAB_NAME%-%RANDOM%.apks"
set "APK_FILE=%AAB_DIR%%AAB_NAME%-universal.apk"

echo Converting "%AAB_PATH%" to Universal APK...
java -jar "%BUNDLETOOL_JAR%" build-apks ^
  --bundle="%AAB_PATH%" ^
  --output="%APKS_FILE%" ^
  --mode=universal ^
  --ks="%KEYSTORE_PATH%" ^
  --ks-pass=pass:android ^
  --ks-key-alias=androiddebugkey ^
  --key-pass=pass:android

if errorlevel 1 (
    echo [ERROR] bundletool conversion failed. Make sure Java 11+ is installed.
    pause
    exit /b 1
)

powershell -NoProfile -Command "Add-Type -AssemblyName System.IO.Compression.FileSystem; $zip=[System.IO.Compression.ZipFile]::OpenRead('%APKS_FILE%'); $entry=$zip.GetEntry('universal.apk'); [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry,'%APK_FILE%',$true); $zip.Dispose()"
del /q "%APKS_FILE%" >nul 2>&1

for %%A in ("%APK_FILE%") do set "APK_BYTES=%%~zA"

echo.
echo === Universal APK Ready ===
echo Filename : %AAB_NAME%-universal.apk
echo Location : %APK_FILE%
echo Size     : %APK_BYTES% bytes
echo ===========================
pause
