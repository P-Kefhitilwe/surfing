# Error-Handling Strategy — SURFING

## 1. Principles

- Centralized exception handling in the Java backend ( `@ControllerAdvice` ).
- Every failure returns a structured JSON `ErrorResponse` with `code`, `message`, `timestamp`, optional `details`.
- Native engine failures are isolated; they do not terminate the Java application.
- Frontend failures do not corrupt transfer state; errors are presented contextually.
- A failed download never silently produces a completed file.

## 2. HTTP Status Code Mapping

| Situation | Status | Error Code |
|-----------|--------|------------|
| Validation failure | 400 | VALIDATION_ERROR |
| Invalid state transition | 409 | INVALID_STATE_TRANSITION |
| Resource not found | 404 | NOT_FOUND |
| Unauthorized / invalid token | 401 | INVALID_TOKEN |
| Expired token | 401 | TOKEN_EXPIRED |
| Revoked token | 401 | TOKEN_REVOKED |
| Range not satisfiable | 416 | RANGE_NOT_SATISFIABLE |
| Engine unavailable | 503 | ENGINE_UNAVAILABLE |
| Engine timeout | 504 | ENGINE_TIMEOUT |
| Internal server error | 500 | INTERNAL_ERROR |
| Storage error | 500 | STORAGE_ERROR |
| Disk full | 507 | INSUFFICIENT_STORAGE |

## 3. IPC Error Handling

- IPC timeouts return `ENGINE_TIMEOUT` (504) without blocking Spring Boot threads.
- Unexpected engine exit triggers reconnection; in-flight jobs return `ENGINE_UNAVAILABLE` until restored.
- Malformed IPC responses are treated as engine errors, logged, and surfaced as `ENGINE_ERROR`.

## 4. Frontend Error Handling

- Validation messages shown inline at the field level.
- Transfer errors shown in the transfer row (persistent, not toast-only).
- Loading and error states for every async operation.
- Retry offered for transient failures (engine timeout, network interruption).

## 5. Logging

- Structured JSON logs.
- Errors logged with stack traces at ERROR level.
- Never log: passwords, plaintext tokens, full download tokens.
- Log rotation with configurable retention.

## 6. Recovery

- Startup reconciliation of database and engine state.
- Missing files/drives detected and reported; jobs not blindly marked failed.
- Interrupted transfers resumable from resume data.
