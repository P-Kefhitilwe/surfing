param(
  [switch]$NoBrowser
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$LogFile = Join-Path $Root "logs\startup.log"

function Write-Log {
  param([string]$Message)
  $ts = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
  "$ts | $Message" | Out-File -FilePath $LogFile -Append
}

Write-Log "=== SURFING startup ==="

# Java 21 preflight
try {
  $javaVersion = & java -version 2>&1 | Select-Object -First 1
  if (-not ($javaVersion -match "version \""21"")) {
    Write-Log "ERROR: Java 21 required. Found: $javaVersion"
    Write-Error "Java 21 is required to run SURFING. Install OpenJDK 21 and try again."
  }
} catch {
  Write-Log "ERROR: Java 21 not found"
  Write-Error "Java 21 is not installed. Install OpenJDK 21 and try again."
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

Write-Log "Data dir: $DataDir"
Write-Log "Engine exe: $env:SURFING_ENGINE_EXE"

# Stop any existing SURFING processes
Get-Process -Name "surfing_node" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Get-Process -Name "java" -ErrorAction SilentlyContinue | Where-Object {
  try { $_.Modules.FileName -like "*backend-1.0.0.jar*" } catch { $false }
} | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 1

# Start engine
if (-not (Test-Path (Join-Path $Root "engine\surfing_node.exe"))) {
  Write-Log "ERROR: Engine executable not found"
  Write-Error "Engine executable missing: engine\surfing_node.exe"
}
$engine = Start-Process -FilePath (Join-Path $Root "engine\surfing_node.exe") -WorkingDirectory (Join-Path $Root "engine") -PassThru -WindowStyle Hidden
Write-Log "Engine started PID=$($engine.Id)"

# Start backend with explicit data dir and port
$javaArgs = @(
  "-jar", (Join-Path $Root "app\backend-1.0.0.jar"),
  "--spring.datasource.url=jdbc:sqlite:$DataDir/surfing.db",
  "--server.port=8081",
  "--spring.web.resources.static-locations=classpath:/static/"
)
$backend = Start-Process -FilePath "java" -ArgumentList $javaArgs -WorkingDirectory $Root -PassThru -WindowStyle Hidden
Write-Log "Backend started PID=$($backend.Id)"

# Wait for health
$healthy = $false
for ($i=0; $i -lt 120; $i++) {
  try {
    $r = Invoke-WebRequest -UseBasicParsing "http://127.0.0.1:8081/api/v1/system/health" -TimeoutSec 2
    if ($r.StatusCode -eq 200) { $healthy = $true; break }
  } catch {}
  Start-Sleep -Milliseconds 500
}

if (-not $healthy) {
  Write-Log "ERROR: Backend did not become healthy within 60 seconds"
  Write-Error "Backend failed to start. Check logs at $LogFile"
}

Write-Log "Backend healthy on http://127.0.0.1:8081"
if (-not $NoBrowser) {
  Start-Process "http://127.0.0.1:8081"
  Write-Log "Browser opened"
}
Write-Log "SURFING started. Backend PID=$($backend.Id) Engine PID=$($engine.Id)"
