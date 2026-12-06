# IPC Protocol Specification — SURFING

## 1. Overview

The Java backend communicates with the native C++ torrent engine over a **versioned IPC protocol**. The engine runs as an independent process; the backend never manipulates engine internals directly.

## 2. Transport

**Primary:** Windows named pipe `\\.\pipe\surfing-ipc`
**Fallback:** Loopback TCP `127.0.0.1:port` (port negotiated at engine startup via a small handshake file or command-line argument)

The pipe name is unique per application instance. The engine creates the pipe; the backend connects as a client.

## 3. Message Framing

All messages are length-prefixed JSON over the pipe:

```
[4-byte big-endian length][UTF-8 JSON payload]
```

The backend reads the 4-byte length, then reads exactly that many bytes as the JSON payload. This prevents unbounded reads and framing ambiguity.

## 4. Protocol Version

Every request and response carries a `protocolVersion` field. The current version is `1`. The backend and engine validate the version on every message; a mismatch results in an error response and possible reconnection.

## 5. Request Format

```json
{
  "requestId": "<uuid>",
  "protocolVersion": 1,
  "operation": "<OPERATION_NAME>",
  "payload": { ... }
}
```

| Field | Type | Description |
|-------|------|-------------|
| requestId | string (uuid) | Unique identifier, echoed in the response |
| protocolVersion | integer | Protocol version (currently 1) |
| operation | string | One of the defined operations |
| payload | object | Operation-specific payload (may be empty) |

## 6. Response Format

```json
{
  "requestId": "<uuid>",
  "protocolVersion": 1,
  "success": true,
  "result": { ... }
}
```

or error:

```json
{
  "requestId": "<uuid>",
  "protocolVersion": 1,
  "success": false,
  "error": {
    "code": "<ERROR_CODE>",
    "message": "<human readable>"
  }
}
```

| Field | Type | Description |
|-------|------|-------------|
| requestId | string | Echoed from the request |
| protocolVersion | integer | Echoed from the request |
| success | boolean | Whether the operation succeeded |
| result | object | Operation-specific result (present when success=true) |
| error | object | Structured error (present when success=false) |

## 7. Operations

| Operation | Direction | Description |
|-----------|-----------|-------------|
| ENGINE_HEALTH | Req↔Resp | Ping engine, verify liveness |
| ADD_MAGNET | Req→Resp | Submit a magnet link |
| ADD_TORRENT_FILE | Req→Resp | Submit a .torrent file |
| GET_METADATA | Req→Resp | Retrieve torrent metadata |
| GET_FILES | Req→Resp | Enumerate files in a torrent |
| SELECT_FILES | Req→Resp | Select files for retrieval |
| START_TRANSFER | Req→Resp | Start downloading selected files |
| PAUSE_TRANSFER | Req→Resp | Pause an active transfer |
| RESUME_TRANSFER | Req→Resp | Resume a paused transfer |
| CANCEL_TRANSFER | Req→Resp | Cancel a transfer |
| REMOVE_TRANSFER | Req→Resp | Remove a transfer from the engine |
| GET_TRANSFER_STATUS | Req→Resp | Get current transfer statistics |
| GET_ENGINE_VERSION | Req→Resp | Get libtorrent/engine version |
| SHUTDOWN | Req→Resp | Orderly engine shutdown |

## 8. Timeouts

- Every backend request has a configurable timeout (default 30s).
- IPC timeouts never block Spring Boot application threads; calls are bounded async operations with completion futures.
- On timeout, the backend marks the operation as failed and initiates health check/reconnection.

## 9. Heartbeats

- The backend sends ENGINE_HEALTH every 10 seconds.
- If no response within 30 seconds (3 missed heartbeats), the backend considers the engine unhealthy and attempts reconnection.
- The engine records `last_heartbeat` in the EngineSession table.

## 10. Reconnection

- If the engine exits unexpectedly, the backend detects process termination.
- The backend attempts to restart the engine and replay persisted state from SQLite.
- Active transfers are reconciled using engine resume data; incomplete transfers are not automatically marked failed.

## 11. Graceful Shutdown

- On backend shutdown: send SHUTDOWN to engine, wait for process exit (bounded timeout), then terminate.
- On engine shutdown request: flush resume data, close sessions, exit cleanly.

## 12. Unexpected Engine Exit

- Database integrity is preserved (SQLite).
- Engine resume data is preserved on disk.
- Transfer metadata is persisted; jobs retain their last known status.
- On restart, the backend reconciles database state with engine state and reports unrecoverable jobs clearly.

## 13. Security

- The pipe/loopback endpoint is bound to the local machine only.
- No authentication layer on IPC (local single-user trust model), but the interface is never exposed to the network.
- ACLs restrict pipe access to the current user where supported.

## 14. Operation Payloads / Results (Summary)

**ADD_MAGNET** payload: `{ magnetUri: string }` → result: `{ jobId: uuid, infohash?: string }`
**ADD_TORRENT_FILE** payload: `{ filePath: string }` → result: `{ jobId: uuid, infohash?: string }`
**GET_METADATA** payload: `{ jobId: uuid }` → result: `{ name, infohash, totalSize, fileCount, files: [{ index, path, size }] }`
**GET_FILES** payload: `{ jobId: uuid }` → result: `{ files: [...] }`
**SELECT_FILES** payload: `{ jobId: uuid, fileIndices: int[] }` → result: `{ jobId: uuid, selectedTotalSize: long }`
**START_TRANSFER** payload: `{ jobId: uuid }` → result: `{ jobId: uuid, status: string }`
**PAUSE_TRANSFER** / **RESUME_TRANSFER** / **CANCEL_TRANSFER** / **REMOVE_TRANSFER** payload: `{ jobId: uuid }` → result: `{ jobId: uuid, status: string }`
**GET_TRANSFER_STATUS** payload: `{ jobId: uuid }` → result: `{ status, progress, downloadedBytes, totalBytes, downloadSpeed, uploadSpeed }`
**GET_ENGINE_VERSION** payload: `{}` → result: `{ version: string }`
**SHUTDOWN** payload: `{}` → result: `{ status: string }`

## 15. Gate

Phase 1 requires this IPC contract to be internally consistent and reviewed before implementation begins.
