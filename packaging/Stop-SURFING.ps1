param(
  [switch]$CleanData
)

$ErrorActionPreference = "SilentlyContinue"

# Stop engine
Get-Process -Name "surfing_node" -ErrorAction SilentlyContinue | Stop-Process -Force

# Stop backend: find java.exe processes whose main module is our jar
$jarName = "backend-1.0.0.jar"
Get-Process -Name "java" -ErrorAction SilentlyContinue | ForEach-Object {
  try {
    $mod = $_.Modules | Where-Object { $_.FileName -like "*$jarName" } | Select-Object -First 1
    if ($mod) { $_ | Stop-Process -Force }
  } catch {}
}

if ($CleanData) {
  $DataDir = Join-Path $env:LOCALAPPDATA "SURFING"
  if (Test-Path $DataDir) { Remove-Item $DataDir -Recurse -Force }
}

Write-Host "SURFING stopped."
