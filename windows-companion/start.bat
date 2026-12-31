@echo off
setlocal
cd /d "%~dp0"
python app.py --auto --pair
if errorlevel 1 (
    echo Phone2Pad could not start. Install Python 3.10 or newer with Tk and add Python to PATH.
    pause
    exit /b 1
)
