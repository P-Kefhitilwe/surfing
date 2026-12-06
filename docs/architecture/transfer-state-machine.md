# Transfer State Machine — SURFING

## States

| State | Description |
|-------|-------------|
| QUEUED | Job accepted, waiting to start |
| FETCHING_METADATA | Engine retrieving torrent metadata |
| READY | Metadata available, files enumerated, awaiting user selection/confirmation |
| DOWNLOADING | Active transfer in progress |
| PAUSED | Transfer paused by user |
| VERIFYING | Piece verification in progress (post-download) |
| COMPLETED | All selected files fully retrieved and verified |
| FAILED | Transfer failed (terminal; requires explicit retry or removal) |
| CANCELLED | Transfer cancelled by user (terminal) |

## Valid Transitions

```
QUEUED      → FETCHING_METADATA  (engine starts metadata fetch)
FETCHING_METADATA → READY        (metadata retrieved successfully)
FETCHING_METADATA → FAILED       (metadata timeout or error)
READY     → DOWNLOADING          (user confirms selection and starts)
READY     → QUEUED               (user returns to queue without starting)
READY     → CANCELLED            (user cancels before start)
DOWNLOADING → PAUSED             (user pauses)
DOWNLOADING → VERIFYING          (all pieces received, verification starts)
DOWNLOADING → FAILED             (network/engine/disk error)
DOWNLOADING → CANCELLED          (user cancels)
PAUSED    → DOWNLOADING          (user resumes)
PAUSED    → CANCELLED            (user cancels while paused)
VERIFYING → COMPLETED            (verification passes)
VERIFYING → FAILED               (verification fails / hash mismatch)
COMPLETED → (terminal)
FAILED    → QUEUED               (explicit user retry)
CANCELLED → QUEUED               (explicit user re-add)
```

## Invalid Transitions (Rejected)

- Any state → COMPLETED except from VERIFYING
- COMPLETED → any state (terminal)
- FAILED → DOWNLOADING (must go through QUEUED/retry)
- CANCELLED → DOWNLOADING (must go through QUEUED/re-add)
- READY → VERIFYING (skips download)
- QUEUED → DOWNLOADING (skips metadata)

## Enforcement

- The backend service layer validates every state transition before persisting.
- Invalid transitions return HTTP 409 with a structured error code `INVALID_STATE_TRANSITION`.
- The engine's actual state is the authority for active transfer statistics; the database reflects the authoritative state after each sync.
- A failed or incomplete transfer is never represented as COMPLETED.

## Persistence

- Every state change is written to `torrent_job.status` and `torrent_job.updated_at` in a single transaction.
- State transition history is implied by `updated_at` and `error_message`; no separate audit table in V1.
