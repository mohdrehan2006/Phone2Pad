param([string]$Destination = (Join-Path $PSScriptRoot "release-debug"))
$ErrorActionPreference = "Stop"
$candidates = @(
  (Join-Path $PSScriptRoot "android-app\app\build\outputs\apk\debug\app-debug.apk"),
  (Join-Path $PSScriptRoot "android-app\app\build\intermediates\apk\debug\app-debug.apk")
)
$apkFile = $candidates | Where-Object { Test-Path -LiteralPath $_ } | ForEach-Object { Get-Item -LiteralPath $_ } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (!$apkFile) { throw "Build debug APK in Android Studio first." }
$apk = $apkFile.FullName
New-Item -ItemType Directory -Path $Destination -Force | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$stage = Join-Path $Destination "Phone2Pad-debug-$stamp"
New-Item -ItemType Directory -Path $stage | Out-Null
Copy-Item -LiteralPath $apk -Destination (Join-Path $stage "Phone2Pad-debug.apk")
Copy-Item -LiteralPath (Join-Path $PSScriptRoot "README.md") -Destination $stage
Copy-Item -LiteralPath (Join-Path $PSScriptRoot "documentation") -Destination $stage -Recurse
$win = Join-Path $stage "windows-companion"
New-Item -ItemType Directory -Path $win | Out-Null
foreach($name in @("app.py","protocol.py","receiver.py","network.py","usb_relay.py","outputs.py","mapping_editor.py","pairing_qr.py","start.bat","start-usb.bat","README.md")) {
  Copy-Item -LiteralPath (Join-Path $PSScriptRoot "windows-companion\$name") -Destination $win
}
Copy-Item -LiteralPath (Join-Path $PSScriptRoot "windows-companion\profiles") -Destination $win -Recurse
Compress-Archive -LiteralPath $stage -DestinationPath "$stage.zip"
Get-FileHash -LiteralPath "$stage.zip" -Algorithm SHA256
