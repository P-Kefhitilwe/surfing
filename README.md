# SURFING

Local torrent retrieval app for Windows 10/11 (64-bit). Modular monolith: C++/libtorrent engine + Java 21 Spring Boot backend + React frontend. All services local; HTTP delivery loopback-bound for IDM compatibility.

## The Story

I wanted to build my own tool — something local, private, and fully under my control — and decided to work on it. SURFING is the result: a modular monolith that retrieves authorized torrent content and serves completed files through a local, IDM-compatible HTTP delivery loop. No cloud, no debrid, no external dependencies. Just your machine, your torrents, your files.

## Prerequisites
- Windows 10/11 x64, 16 GB RAM recommended
- OpenJDK 21, Maven, Node.js 20+
- CMake + MSVC Build Tools (for engine)
- Inno Setup 6 (for installer packaging, optional)

## Run (dev)
1. **Engine** (named pipe `\\.\pipe\surfing-ipc`):
   ```powershell
   cd C:\Dev\SURFING\torrent-engine\cmake-build-msvc\Release
   .\surfing_node.exe
   ```
2. **Backend** (`http://127.0.0.1:8081`):
   ```powershell
   cd C:\Dev\SURFING\backend
   C:\Tools\apache-maven-3.9.9\bin\mvn.cmd spring-boot:run
   ```
3. **Frontend** (`http://127.0.0.1:5173`, proxies `/api` to backend):
   ```powershell
   cd C:\Dev\SURFING\frontend
   npm install
   npm run dev
   ```

## Build/Test
```powershell
# Backend
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd -f C:\Dev\SURFING\backend\pom.xml test
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd -f C:\Dev\SURFING\backend\pom.xml -DskipTests package

# Frontend
cd C:\Dev\SURFING\frontend; npm test; npm run build

# Engine
cmake --build C:\Dev\SURFING\torrent-engine\cmake-build-msvc --config Release
```

## Packaging (Windows)
`scripts\build.ps1 -Package` builds the app and produces:
- Portable zip: `build\dist\SURFING-portable-1.0.0.zip`
- Inno Setup installer: `build\installer\SURFING-Setup-1.0.0.exe` (when ISCC is installed)

The packaged app serves the frontend from the Spring Boot backend on `http://127.0.0.1:8081`, starts the native engine, and stores data under `%LOCALAPPDATA%\SURFING`. Java 21 must be installed on the target machine.

## Notes
- OpenAPI contract: `contracts/api/openapi.yaml` (runtime backend is 8081).
- Flyway enabled with baseline-on-migrate for existing local DBs; schema in `backend/src/main/resources/db/migration/V1__initial_schema.sql`.
- Settings are persisted in DB and pushed best-effort to engine (`SET_SETTINGS`).
- Download tokens are loopback HTTP delivery tokens; downloads support `Range`/`HEAD`.

## Release
See `RELEASE_NOTES.md` for v1.0.0 release notes, install instructions, and known limitations. Packaged artifacts are produced by `scripts\build.ps1 -Package`:
- `build\installer\SURFING-Setup-1.0.0.exe` (Inno Setup, code-signed)
- `build\dist\SURFING-portable-1.0.0.zip`
