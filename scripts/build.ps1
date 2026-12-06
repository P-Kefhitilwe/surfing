# SURFING Build Script (PowerShell)
# Requires: Visual Studio Build Tools (C++ workload + CMake), Java 21, Maven, Node.js

param(
    [switch]$SkipEngine,
    [switch]$SkipFrontend,
    [switch]$SkipBackend,
    [switch]$Package
)

$ErrorActionPreference = "Stop"
$Root = Resolve-Path "."
$BackendDir = Join-Path $Root "backend"
$FrontendDir = Join-Path $Root "frontend"
$EngineDir = Join-Path $Root "torrent-engine"

Write-Host "=== SURFING Build ===" -ForegroundColor Cyan

if (-not $SkipBackend) {
    Write-Host "Building backend (Maven)..." -ForegroundColor Green
    & "C:\Tools\apache-maven-3.9.9\bin\mvn.cmd" -q -f "$BackendDir\pom.xml" clean package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "Backend build failed" }
}

if (-not $SkipEngine) {
    Write-Host "Building native torrent engine (CMake)..." -ForegroundColor Green
    New-Item -ItemType Directory -Path "$EngineDir\cmake-build-msvc" -Force | Out-Null
    & cmake -S "$EngineDir" -B "$EngineDir\cmake-build-msvc"
    if ($LASTEXITCODE -ne 0) { throw "Engine CMake configure failed" }
    & cmake --build "$EngineDir\cmake-build-msvc" --config Release
    if ($LASTEXITCODE -ne 0) { throw "Engine build failed" }
}

if (-not $SkipFrontend) {
    Write-Host "Building frontend (Vite)..." -ForegroundColor Green
    Push-Location $FrontendDir
    try {
        npm ci
        if ($LASTEXITCODE -ne 0) { throw "npm ci failed" }
        npm run build
        if ($LASTEXITCODE -ne 0) { throw "Frontend build failed" }
    } finally { Pop-Location }
}

if ($Package) {
    $Pkg = Join-Path $Root "build\package"
    if (Test-Path $Pkg) { Remove-Item $Pkg -Recurse -Force }
    New-Item -ItemType Directory -Force -Path "$Pkg\app","$Pkg\engine" | Out-Null
    Copy-Item "$BackendDir\target\backend-1.0.0.jar" "$Pkg\app\" -Force
    Copy-Item "$EngineDir\cmake-build-msvc\Release\surfing_node.exe" "$Pkg\engine\" -Force
    Copy-Item "$EngineDir\cmake-build-msvc\Release\torrent-rasterbar.dll" "$Pkg\engine\" -Force
    & (Join-Path $Root "packaging\Build-Portable.ps1")
    $iscc = "C:\Users\pc\AppData\Local\Programs\Inno Setup 6\ISCC.exe"
    if (Test-Path $iscc) {
        & $iscc (Join-Path $Root "packaging\SURFING.iss")
        if ($LASTEXITCODE -ne 0) { throw "Installer build failed" }
    } else {
        Write-Warning "ISCC.exe not found; portable package created, installer skipped."
    }
}

Write-Host "=== Build Complete ===" -ForegroundColor Cyan
