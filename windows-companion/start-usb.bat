@echo off
setlocal
cd /d "%~dp0"
set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not exist "%ADB%" set "ADB=adb"
echo Phone2Pad USB test: connect your unlocked phone with USB debugging enabled.
"%ADB%" -d get-state
if errorlevel 1 goto failure
"%ADB%" -d reverse --no-rebind tcp:45820 tcp:45820
if errorlevel 1 goto failure
echo USB reverse relay ready. Use the receiver's QR code for 127.0.0.1.
python app.py --usb --pair
set "APP_EXIT=%ERRORLEVEL%"
"%ADB%" -d reverse --remove tcp:45820
if not "%APP_EXIT%"=="0" (
    echo Phone2Pad could not start. Check Python and Tk installation.
    pause
)
exit /b %APP_EXIT%
:failure
echo Could not establish USB relay. Check USB debugging permission, phone connection and any existing reverse relay.
pause
exit /b 1
