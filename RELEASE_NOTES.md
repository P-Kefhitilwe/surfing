# SURFING v1.0.0 — Release Notes

## What's new
- **Local torrent retrieval app** for Windows 10/11 (64-bit)
- **C++/libtorrent engine** (`surfing_node.exe`) via named-pipe IPC
- **Java 21 Spring Boot backend** REST API on `http://127.0.0.1:8081`
- **React + Vite frontend** served by the backend in packaged mode
- **SQLite database** with Flyway migrations
- **IDM-compatible HTTP download** with Range/HEAD support and revocable tokens

## Packaged distribution
- **Installer:** `build\installer\SURFING-Setup-1.0.0.exe` (Inno Setup, code-signed)
- **Portable:** `build\dist\SURFING-portable-1.0.0.zip`
- Installs engine + backend + frontend; starts via Start menu shortcut
- Stores data in `%LOCALAPPDATA%\SURFING`, downloads in `%USERPROFILE%\Downloads\SURFING`
- **Requires Java 21** (checked at startup with a clear error if missing)

## Build & test
```powershell
# Backend
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml test
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml -DskipTests package

# Frontend
cd frontend; npm test; npm run build

# Engine
cmake --build torrent-engine\cmake-build-msvc --config Release

# Full package (installer + portable)
scripts\build.ps1 -Package
```

## Running as a background Windows service
SURFING is not registered as a Windows service by default. To run it persistently:

**Option A — NSSM (recommended):**
```powershell
nssm install SURFING "powershell.exe" "-ExecutionPolicy Bypass -File `"C:\Program Files\SURFING\bin\Start-SURFING.ps1`""
nssm set SURFING Start SERVICE_AUTO_START
nssm start SURFING
```

**Option B — Windows Scheduled Task:**
Create a task that runs `powershell.exe -ExecutionPolicy Bypass -File "C:\Program Files\SURFING\bin\Start-SURFING.ps1"` at user logon, hidden, with "Run whether user is logged on or not".

**Option C — Manual:** Launch from the Start menu shortcut; the app starts the engine + backend and opens the UI.

## Known limitations
- No auto-updater; download new installer for updates
- Windows service not registered by default (use NSSM or Scheduled Task above for background service)
- Tested on Windows 10/11 x64 with Java 21
- Download completion requires torrent peers/seeds available on the network

## Install
Run `SURFING-Setup-1.0.0.exe`, then launch from Start menu. The app starts the engine and backend automatically and opens the UI in your default browser.
