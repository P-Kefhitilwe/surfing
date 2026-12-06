# System Architecture — SURFING

## 1. Overview

SURFING is a local, single-user Windows application that retrieves authorized torrent content and serves completed files via IDM-compatible local HTTP. It is a **modular monolith** with a **separately running native torrent-engine process**. No cloud, no VPS, no debrid, no external databases.

## 2. Component Diagram

```
                          WINDOWS COMPUTER
                                 |
                         SURFING APPLICATION
                                 |
          +----------------------+----------------------+
          |                                             |
   FRONTEND UI                                   JAVA BACKEND
   React + TS + Vite                          Spring Boot 3.x, Java 21
          |                                             |
          |                                    REST API (/api/v1)
          |                                             |
          |                            +----------------+----------------+
          |                            |                |                 |
          |                        Torrent        Storage         Download
          |                        Service        Service         Service
          |                            |                |                 |
          |                            +----------------+----------------+
          |                                             |
          |                                    SQLite DB (Flyway)
          |                                             |
          |                                    LOCAL IPC
          |                                             |
          |                              C++ TORRENT ENGINE
          |                              (libtorrent, named pipe)
          |                                             |
          |                                    BITTORRENT NETWORK
          |                                             |
          +---------------------------------------------+
                                                        |
                                                LOCAL FILE STORAGE
                                                        |
                                              HTTP DOWNLOAD SERVER
                                                        |
                                                        |
                                                      IDM (client)
```

## 3. Component Responsibilities

### Frontend (React/TS/Vite)
- Navigation: Transfers, Files, Settings
- Magnet-link input, .torrent upload
- Metadata inspection dialog
- File selection, transfer monitoring
- Copy/open HTTP links, open folder, delete
- Settings management
- Communicates **only** with Java backend via REST

### Java Backend (Spring Boot, Java 21)
- REST API, DTOs, validation, centralized exception handling
- Torrent job lifecycle orchestration
- IPC client to native engine (named pipe)
- SQLite persistence via Flyway migrations
- Local HTTP download server (GET/HEAD/Range, token-auth, streaming)
- Storage management (disk space, incomplete/completed dirs)
- Settings, authentication, recovery

### Native Torrent Engine (C++ / libtorrent)
- Independent process, started/stopped by backend
- Magnet/.torrent ingestion, metadata retrieval
- File enumeration, file selection
- Transfer lifecycle (start/pause/resume/cancel/remove)
- Progress reporting, piece verification, resume data
- IPC protocol (versioned, JSON over named pipe)
- **Never** exposed to public network

### Database (SQLite)
- TorrentJob, TorrentFile, ApplicationSetting, DownloadToken, EngineSession
- UUID PKs, FKs, indexes
- No file contents stored

### HTTP Delivery Service
- Implemented in Java backend
- Loopback-bound by default
- GET /api/v1/downloads/{fileId}, HEAD
- Range requests (206), partial content, resumable
- Cryptographically random revocable tokens (hashes stored, not plaintext)
- Bounded-memory streaming; no large files in memory

## 4. Directory Layout (Runtime)

```
SURFING/
  application/
  data/
    database/
    logs/
    configuration/
  downloads/
    incomplete/
    completed/
  engine/
  backups/
```

Configurable download location; application data separate from downloaded content.

## 5. Security Boundaries

- All services bind to loopback by default
- No public exposure of engine IPC or file serving
- Download tokens unguessable, hashed at rest, revocable, scoped per-file
- Path traversal and symlink abuse prevented
- No open proxy, no arbitrary filesystem browsing, no traffic obfuscation

## 6. Transfer State Machine

`QUEUED → FETCHING_METADATA → READY → DOWNLOADING → PAUSED → VERIFYING → COMPLETED`
`→ FAILED` (from any active state), `→ CANCELLED` (from QUEUED/DOWNLOADING/PAUSED)
Invalid transitions rejected; failed/incomplete never shown as completed.

## 7. IPC Contract (Summary)

- Transport: Windows named pipe `\\.\pipe\surfing-ipc` (loopback TCP fallback)
- Framing: length-prefixed JSON
- Every request: `requestId`, `protocolVersion`, `operation`, `payload`
- Every response: `requestId`, `success`, `result` or `error`
- Operations: ENGINE_HEALTH, ADD_MAGNET, ADD_TORRENT_FILE, GET_METADATA, GET_FILES, SELECT_FILES, START_TRANSFER, PAUSE_TRANSFER, RESUME_TRANSFER, CANCEL_TRANSFER, REMOVE_TRANSFER, GET_TRANSFER_STATUS, GET_ENGINE_VERSION, SHUTDOWN
- Timeouts, heartbeats, reconnection, process monitoring, graceful shutdown; IPC never blocks Spring Boot threads

## 8. Data Model (SQLite Migrations)

**TorrentJob**: id, infohash, source_type, source_reference, name, status, total_size, downloaded_size, progress, download_speed, upload_speed, created_at, updated_at, error_message

**TorrentFile**: id, job_id, relative_path, file_size, downloaded_size, selected, completion_status

**ApplicationSetting**: id, setting_key, setting_value, updated_at

**DownloadToken**: id, file_id, token_hash, created_at, expires_at, revoked_at

**EngineSession**: id, engine_version, process_id, started_at, last_heartbeat, status

## 9. Testing Strategy

- Backend: JUnit 5 + Spring Boot Test (repository, service, controller, IPC mock)
- Engine: C++ unit tests (startup/shutdown, IPC parsing, metadata, file enum, transfer lifecycle, resume)
- Frontend: Vitest + React Testing Library + Playwright E2E
- HTTP: Range/HEAD/206/416/404/401, IDM resume, file-hash verification
- E2E acceptance: lawful test torrent, full flow with hash comparison

## 10. Phase 0 Gate

Environment inspected; toolchain gaps catalogued (C++ compiler, CMake, libtorrent missing); risks identified. Report ready for review before Phase 1.
