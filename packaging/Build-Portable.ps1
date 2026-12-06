$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$Pkg = Join-Path $Root "build\package"
$Dist = Join-Path $Root "build\dist\SURFING-portable"
if (Test-Path $Dist) { Remove-Item $Dist -Recurse -Force }
New-Item -ItemType Directory -Force -Path (Join-Path $Dist "bin") | Out-Null
Copy-Item (Join-Path $Pkg "app") $Dist -Recurse -Force
Copy-Item (Join-Path $Pkg "engine") $Dist -Recurse -Force
Copy-Item (Join-Path $Root "packaging\Start-SURFING.ps1") (Join-Path $Dist "bin\Start-SURFING.ps1") -Force
Copy-Item (Join-Path $Root "packaging\Stop-SURFING.ps1") (Join-Path $Dist "bin\Stop-SURFING.ps1") -Force
Compress-Archive -Path (Join-Path $Dist "*") -DestinationPath (Join-Path $Root "build\dist\SURFING-portable-1.0.0.zip") -Force
Write-Host "Portable package created."
