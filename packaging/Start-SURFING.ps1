$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot

# Java 21 preflight
try {
  $javaVersion = & java -version 2>&1 | Select-Object -First 1
  if (-not ($javaVersion -match "version \"21")) {
    Write-Error "Java 21 is required to run SURFING. Found: $javaVersion"
  }
} catch {
  Write-Error "Java 21 is not installed. Please install OpenJDK 21 (Eclipse Adoptium recommended) and re-run the installer."
}

$DataDir = Join-Path $env:LOCALAPPDATA "SURFING"
$LogsDir = Join-Path $DataDir "logs"
$Downloads = Join-Path $env:USERPROFILE "Downloads\SURFING"
$Incomplete = Join-Path $Downloads "incomplete"
$Completed = Join-Path $Downloads "completed"
New-Item -ItemType Directory -Force -Path $DataDir,$LogsDir,$Downloads,$Incomplete,$Completed | Out-Null

$env:SURFING_DATA_DIR = $DataDir
$env:SURFING_PORT = "8081"
$env:SURFING_ENGINE_EXE = Join-Path $Root "engine\surfing_node.exe"

$engine = Start-Process -FilePath (Join-Path $Root "engine\surfing_node.exe") -WorkingDirectory (Join-Path $Root "engine") -PassThru -WindowStyle Hidden
Start-Sleep -Seconds 1
$javaArgs = @("-jar", (Join-Path $Root "app\backend-1.0.0.jar"), "--spring.datasource.url=jdbc:sqlite:$DataDir/surfing.db", "--server.port=8081")
$backend = Start-Process -FilePath "java" -ArgumentList $javaArgs -WorkingDirectory $Root -PassThru -WindowStyle Hidden

for ($i=0; $i -lt 60; $i++) {
  try {
    $r = Invoke-WebRequest -UseBasicParsing "http://127.0.0.1:8081/api/v1/system/health" -TimeoutSec 2
    if ($r.StatusCode -eq 200) { break }
  } catch {}
  Start-Sleep -Milliseconds 500
}
Start-Process "http://127.0.0.1:8081"
Write-Host "SURFING started. Backend PID=$($backend.Id) Engine PID=$($engine.Id)"
