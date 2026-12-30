@echo off
setlocal
cd /d "%~dp0"
echo Phone2Pad USB mode: connect your unlocked phone with USB debugging enabled.
echo The companion will manage the relay and reconnect automatically.
python app.py --usb --pair
if errorlevel 1 (
    echo Phone2Pad could not start. Check Python and Tk installation.
    pause
    exit /b 1
)
