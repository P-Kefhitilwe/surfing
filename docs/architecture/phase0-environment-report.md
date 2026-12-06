# PHASE 0 — Environment & Requirements Report

## 1. Installed Toolchain

| Tool | Version | Location | Status |
|------|---------|----------|--------|
| Java (OpenJDK / Temurin) | 21.0.13 LTS | `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot` | **Installed** |
| Apache Maven | 3.9.9 | `C:\Tools\apache-maven-3.9.9` | **Installed (not on PATH)** |
| Node.js | v24.20.0 | PATH | **Installed** |
| npm | 11.19.0 | PATH | **Installed** |
| Git | 2.45.1.windows.1 | PATH | **Installed** |
| PowerShell | 5.1 | System | **Installed** |
| OS | Windows 11, 64-bit (build 10.0) | — | **Target matches** |

## 2. Missing Dependencies

| Dependency | Status | Impact | Resolution |
|------------|--------|--------|------------|
| C++ compiler (g++ / clang / cl.exe) | **Missing** | Blocks native torrent engine build | Install Visual Studio Build Tools or MSYS2/MinGW |
| CMake | **Missing** | Blocks libtorrent + engine CMake build | Install CMake (bundled with VS Build Tools or standalone) |
| libtorrent | **Missing** | Core torrent engine dependency | Build from source via CMake or acquire via vcpkg |
| vcpkg / winget / choco / scoop | **Missing** | No Windows package manager available | Manual install or install a package manager first |
| Maven on PATH | **Missing** | `mvn` not directly invocable | Add `C:\Tools\apache-maven-3.9.9\bin` to PATH or use full path |

## 3. Additional JDKs Available

`C:\Users\pc\.jdks` contains:
- openjdk-25.0.2
- openjdk-26.0.2.1

The project targets **Java 21** specifically; the Adoptium JDK 21.0.13 at `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot` must be used to avoid version mismatch.

## 4. C++ & libtorrent Compatibility

No C++ toolchain is present on this machine. Windows build strategy options:

**Option A — Visual Studio Build Tools (recommended)**
- Install "Build Tools for Visual Studio 2022" with C++ workload
- Provides MSVC compiler (`cl.exe`), linker, MSBuild, and CMake
- Native Windows libtorrent build via CMake
- Best integration with Windows named pipes / IOCP

**Option B — MSYS2 / MinGW-w64**
- Provides g++, make, CMake
- Requires MinGW-compatible libtorrent build
- Named pipe support is more limited on MinGW than MSVC

**Recommendation:** Option A. MSVC gives the most reliable Windows named-pipe IPC and direct libtorrent Windows support. libtorrent officially supports MSVC builds.

## 5. Windows Build Strategy

1. Install Visual Studio Build Tools (C++ workload + CMake).
2. Add `cl.exe` and `cmake` to PATH.
3. Build libtorrent as a static library via CMake with Windows-appropriate options (disable DHT/extENSIONS as needed for minimal build, keep session/alerts).
4. Build the C++ torrent-engine executable linking libtorrent statically.
5. Build the Java backend with Maven (Java 21, add Maven to PATH).
6. Build the frontend with Vite + npm.
7. Package as a single Windows launcher (backend JAR + engine executable + static frontend).

Minimum supported Windows version: **Windows 10 64-bit** (matches target).

## 6. Compatibility Risks

| Risk | Severity | Mitigation |
|------|----------|------------|
| No C++ toolchain installed | High | Install VS Build Tools before Phase 2 |
| libtorrent not pre-installed | High | Build from source during Phase 2 |
| Maven not on PATH | Medium | Document full path or add to PATH in setup script |
| Node.js v24 (newer than LTS) | Low | Pin Node version in frontend package.json engines; test on LTS if possible |
| Named-pipe IPC on Windows | Medium | Use `\\.\pipe\surfing-ipc` with ACLs; fallback to loopback TCP if needed |
| 16 GB RAM constraint | Low | Bound engine memory, streaming downloads, bounded cache |

## 7. Proposed Repository Structure

```
C:\surfing\
├── frontend/              # React + TypeScript + Vite
├── backend/               # Java 21 + Spring Boot + Maven
├── torrent-engine/        # C++ + libtorrent + CMake
├── contracts/             # API, IPC, schema definitions
│   ├── api/
│   ├── ipc/
│   └── schemas/
├── docs/                  # Architecture, API, security, testing, deployment
├── scripts/               # Build, package, launch scripts
├── config/                # Configuration templates
├── .gitignore
└── README.md
```

## 8. Final Architecture (Summary)

**Modular monolith with separate native engine process.**

- **Frontend** (React/TS/Vite) → REST → **Java Backend** (Spring Boot 3.x, Java 21)
- **Java Backend** ↔ local IPC ↔ **C++ Torrent Engine** (libtorrent)
- **SQLite** (Flyway migrations) for persistence
- **Local HTTP download server** (Java backend, loopback-bound) for IDM delivery
- All services on localhost; nothing exposed to public network

## 9. IPC Design

- **Transport:** Windows named pipe `\\.\pipe\surfing-ipc` (primary), loopback TCP fallback
- **Framing:** Length-prefixed JSON messages
- **Version:** Protocol version field in every request/response
- **Message fields:** `requestId`, `protocolVersion`, `operation`, `payload`
- **Response fields:** `requestId`, `success`, `result` or `error`
- **Operations:** ENGINE_HEALTH, ADD_MAGNET, ADD_TORRENT_FILE, GET_METADATA, GET_FILES, SELECT_FILES, START_TRANSFER, PAUSE_TRANSFER, RESUME_TRANSFER, CANCEL_TRANSFER, REMOVE_TRANSFER, GET_TRANSFER_STATUS, GET_ENGINE_VERSION, SHUTDOWN
- **Resilience:** Timeouts per request, heartbeat, reconnection, process monitoring, graceful shutdown; IPC timeouts never block Spring Boot threads (bounded async calls)

## 10. Database Design (SQLite + Flyway)

Entities: `TorrentJob`, `TorrentFile`, `ApplicationSetting`, `DownloadToken`, `EngineSession`
- UUID primary keys, foreign keys, indexes on `job_id`, `infohash`, `status`, `file_id`
- Migration versioned schema; every schema change via Flyway
- No file contents stored in SQLite; only metadata and state

## 11. API Contract (Outline)

Versioned: `/api/v1`

| Domain | Endpoints |
|--------|-----------|
| Torrents | POST /torrents, GET /torrents, GET /torrents/{id}, POST /torrents/{id}/inspect, POST /torrents/{id}/select-files, POST /torrents/{id}/start, POST /torrents/{id}/pause, POST /torrents/{id}/resume, POST /torrents/{id}/cancel, DELETE /torrents/{id} |
| Files | GET /files, GET /files/{id}, DELETE /files/{id} |
| Downloads | POST /downloads/{fileId}/token, GET /downloads/{fileId}, HEAD /downloads/{fileId}, DELETE /downloads/tokens/{tokenId} |
| Settings | GET /settings, PUT /settings |
| System | GET /system/status, GET /system/health |

- Consistent JSON responses, correct HTTP status codes, centralized exception handling, OpenAPI documentation

## 12. Testing Strategy

- **Backend:** JUnit 5 + Spring Boot Test; repository, service, controller, IPC mock tests
- **Engine:** C++ unit tests (Catch2/GoogleTest); metadata retrieval, file enumeration, transfer lifecycle, resume data
- **Frontend:** Vitest + React Testing Library + Playwright E2E
- **HTTP:** Range/HEAD/206/416/404/401 tests, IDM resume verification, file-hash comparison
- **E2E acceptance:** Lawful test torrent with known hashes; full flow magnet → metadata → select → retrieve → IDM download → resume → hash verify → restart recovery

## 13. Estimated Implementation Complexity by Phase

| Phase | Complexity | Notes |
|-------|-----------|-------|
| Phase 0 — Discovery | Low | Complete (this report) |
| Phase 1 — Architecture & Contracts | Medium | Requires VS Build Tools install first |
| Phase 2 — Native Engine | High | C++/libtorrent learning curve, Windows build |
| Phase 3 — Java Backend | Medium | Standard Spring Boot |
| Phase 4 — Engine Integration | Medium | IPC client, process management |
| Phase 5 — Persistence & Recovery | Medium | SQLite, Flyway, reconciliation |
| Phase 6 — Storage Management | Medium | Disk space, safe paths |
| Phase 7 — HTTP Delivery | Medium | Range requests, tokens, streaming |
| Phase 8 — Security & Reliability | Medium | Threat model, path traversal, token security |
| Phase 9 — UI Implementation | High | React frontend after backend gates pass |
| Phase 10 — E2E Verification | Medium | Full acceptance suite |
| Phase 11 — Windows Packaging | Medium | Launcher, first-run, graceful shutdown |

## 14. Gate Status

**PHASE 0 GATE: PASSED** — Environment inspected, dependencies catalogued, risks identified. No implementation has begun.

**Next step:** Review this architecture report. Once coherent and agreed, proceed to PHASE 1 (architecture & contracts), which requires installing Visual Studio Build Tools (C++ workload + CMake) before any engine code is written.
