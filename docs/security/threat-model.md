# Security Threat Model — SURFING

## 1. Scope

SURFING is a local, single-user Windows application. The threat model covers the backend, frontend, native engine, IPC, database, filesystem, and HTTP download service. All services bind to loopback by default.

## 2. Assets

- User-downloaded files (local storage)
- Torrent metadata and infohashes
- Download tokens (grant access to files over HTTP)
- Application settings and state (SQLite)
- IPC channel between backend and engine
- Engine process and libtorrent session

## 3. Threat Actors

- Local malicious software running under the same user account
- Local user error (accidental deletion, misconfiguration)
- Remote peers in the BitTorrent swarm (standard torrent protocol risks only)
- Web-originated requests to the local backend (CSRF, XSS via frontend)

## 4. Threats and Mitigations

| # | Threat | Severity | Mitigation |
|---|--------|----------|------------|
| T1 | Remote access to file-serving endpoints | High | Bind HTTP server to 127.0.0.1 only; no public network exposure |
| T2 | Download token guessing / enumeration | High | Cryptographically random tokens (SecureRandom, 256-bit); stored as hashes (SHA-256); scoped per-file; expiration and revocation |
| T3 | Token leakage in logs | Medium | Never log plaintext tokens; log only token IDs or hashes |
| T4 | Path traversal via file download/delete | High | Validate and canonicalize all paths; reject `..`, absolute paths, symlinks outside storage root |
| T5 | Arbitrary file read via download endpoint | High | Serve only files registered in `torrent_file` table within configured storage directories |
| T6 | IPC abuse by local process | Medium | Named pipe ACLs restricted to current user; loopback TCP fallback bound to 127.0.0.1 |
| T7 | CSRF against state-changing endpoints | Medium | Frontend is same-origin; backend rejects non-JSON content types where applicable; local-only binding reduces remote CSRF surface |
| T8 | Malicious .torrent / magnet input | Medium | Validate format; reject malformed input; size limits on uploads; engine sandbox considerations |
| T9 | Disk exhaustion | Medium | Check available space before transfer; free-space warning threshold; prevent unsafe disk exhaustion |
| T10 | Engine crash corrupting state | Medium | Resume data persisted; SQLite integrity; startup reconciliation; failed/incomplete never shown as completed |
| T11 | Sensitive data in logs | Low | No passwords, secrets, or plaintext tokens in structured logs |
| T12 | Unsafe deserialization | Low | JSON only; no object deserialization from untrusted sources |

## 5. Security Boundaries

- **Network boundary:** All services loopback-only. No public ports.
- **Filesystem boundary:** Downloads confined to configured directories; no arbitrary filesystem browsing.
- **IPC boundary:** Engine control interface never exposed to network.
- **Token boundary:** Download tokens scoped to individual files, hashed at rest, revocable, time-limited.

## 6. What SURFING Does NOT Implement

- Open proxy
- Remote arbitrary file serving
- Public unauthenticated administration
- Traffic obfuscation or ISP-evasion features
- Anonymous downloading claims

## 7. Assumptions

- Single-user local workstation; OS user isolation is the primary trust boundary.
- The user is responsible for the lawfulness of retrieved content.
- Standard BitTorrent protocol risks (peer IP exposure to swarm) are inherent and not mitigated by this application.

## 8. Review Cadence

Threat model reviewed at Phase 8 (Security & Reliability) and before any network-facing change.
