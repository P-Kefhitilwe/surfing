param()
$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$Exe = Join-Path $Root "engine\surfing_node.exe"
if (-not (Test-Path $Exe)) { throw "Engine not found: $Exe" }
Start-Process -FilePath $Exe -WorkingDirectory (Split-Path $Exe) -WindowStyle Hidden
Write-Host "Engine started."
