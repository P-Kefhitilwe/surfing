# Test Plan — SURFING

## 1. Backend (JUnit 5 + Spring Boot Test)

- Repository tests: CRUD for TorrentJob, TorrentFile, ApplicationSetting, DownloadToken, EngineSession
- Service tests: state transitions, validation, storage operations
- Controller tests: endpoint contracts, status codes, error responses
- IPC mock tests: engine failure, timeout, malformed response, reconnection
- Download authorization: token creation, verification, expiration, revocation
- Storage: disk space check, path validation, insufficient storage

## 2. Native Engine (C++ Unit Tests)

- Startup / shutdown
- IPC message parsing and framing
- Magnet ingestion, infohash extraction
- .torrent file ingestion
- Metadata retrieval (name, infohash, size, file list)
- File enumeration and selection
- Transfer lifecycle: start, pause, resume, cancel, remove
- Progress reporting and statistics
- Resume data save/load
- Invalid input handling

## 3. Frontend (Vitest + React Testing Library + Playwright)

- Navigation between Transfers, Files, Settings
- Magnet link submission and validation
- .torrent file upload
- Metadata inspection dialog and file selection
- Transfer actions: start, pause, resume, cancel, remove
- File operations: copy link, open in IDM, open folder, delete
- Settings save and validation
- Loading, empty, and error states

## 4. HTTP Delivery

- Full-file download (200)
- HEAD request (200)
- Valid byte range (206)
- Invalid byte range (416)
- Unknown file (404)
- Invalid / expired / revoked token (401)
- Interrupted download and resume
- Concurrent connections
- Large-file streaming (bounded memory)
- IDM integration: interrupt, resume, hash verification

## 5. End-to-End Acceptance

Using a lawful test torrent with known file hashes:
1. Launch SURFING
2. Submit magnet link
3. Retrieve metadata
4. Inspect file list
5. Select one file
6. Confirm retrieval
7. Start transfer; observe actual progress
8. Wait for completion; verify piece integrity
9. Generate download link
10. Open in IDM; start HTTP download
11. Interrupt download
12. Resume through IDM
13. Complete download
14. Compare source and downloaded file hashes
15. Restart SURFING; verify persisted state

Pass requires actual retrieved content and final downloaded content to match.

## 6. Failure Scenarios

Invalid magnet, invalid torrent file, metadata timeout, no peers, network interruption, engine crash, backend crash, database lock/corruption, disk full, external drive disconnected, permission denied, duplicate torrent, interrupted transfer, invalid IPC response, expired/revoked token, IDM interruption, shutdown during retrieval.

## 7. Gate Criteria

- Backend tests pass
- Engine tests pass
- Frontend tests pass
- Integration tests pass
- E2E acceptance test passes
