-- Flyway migration V1__initial_schema.sql
PRAGMA foreign_keys = ON;

-- TorrentJob
CREATE TABLE IF NOT EXISTS torrent_job (
    id                TEXT PRIMARY KEY,
    infohash          TEXT NOT NULL,
    source_type       TEXT NOT NULL CHECK (source_type IN ('MAGNET', 'TORRENT_FILE')),
    source_reference  TEXT NOT NULL,
    name              TEXT NOT NULL,
    status            TEXT NOT NULL CHECK (status IN ('QUEUED','FETCHING_METADATA','READY','DOWNLOADING','PAUSED','VERIFYING','COMPLETED','FAILED','CANCELLED')),
    total_size        INTEGER NOT NULL DEFAULT 0,
    downloaded_size   INTEGER NOT NULL DEFAULT 0,
    progress          REAL NOT NULL DEFAULT 0,
    download_speed    INTEGER NOT NULL DEFAULT 0,
    upload_speed      INTEGER NOT NULL DEFAULT 0,
    created_at        TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at        TEXT NOT NULL DEFAULT (datetime('now')),
    error_message     TEXT
);

CREATE INDEX IF NOT EXISTS idx_torrent_job_infohash ON torrent_job(infohash);
CREATE INDEX IF NOT EXISTS idx_torrent_job_status ON torrent_job(status);
CREATE INDEX IF NOT EXISTS idx_torrent_job_updated_at ON torrent_job(updated_at);

-- TorrentFile
CREATE TABLE IF NOT EXISTS torrent_file (
    id                TEXT PRIMARY KEY,
    job_id            TEXT NOT NULL,
    relative_path     TEXT NOT NULL,
    file_size         INTEGER NOT NULL DEFAULT 0,
    downloaded_size   INTEGER NOT NULL DEFAULT 0,
    selected          INTEGER NOT NULL DEFAULT 0 CHECK (selected IN (0,1)),
    completion_status TEXT NOT NULL DEFAULT 'NOT_STARTED' CHECK (completion_status IN ('NOT_STARTED','PARTIAL','COMPLETE')),
    FOREIGN KEY (job_id) REFERENCES torrent_job(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_torrent_file_job_id ON torrent_file(job_id);
CREATE INDEX IF NOT EXISTS idx_torrent_file_completion_status ON torrent_file(completion_status);

-- ApplicationSetting
CREATE TABLE IF NOT EXISTS application_setting (
    id          TEXT PRIMARY KEY,
    setting_key TEXT NOT NULL UNIQUE,
    setting_value TEXT,
    updated_at  TEXT NOT NULL DEFAULT (datetime('now'))
);

-- DownloadToken
CREATE TABLE IF NOT EXISTS download_token (
    id          TEXT PRIMARY KEY,
    file_id     TEXT NOT NULL,
    token_hash  TEXT NOT NULL,
    created_at  TEXT NOT NULL DEFAULT (datetime('now')),
    expires_at  TEXT NOT NULL,
    revoked_at  TEXT,
    FOREIGN KEY (file_id) REFERENCES torrent_file(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_download_token_file_id ON download_token(file_id);
CREATE INDEX IF NOT EXISTS idx_download_token_expires_at ON download_token(expires_at);

-- EngineSession
CREATE TABLE IF NOT EXISTS engine_session (
    id             TEXT PRIMARY KEY,
    engine_version TEXT,
    process_id     INTEGER,
    started_at     TEXT NOT NULL DEFAULT (datetime('now')),
    last_heartbeat TEXT,
    status         TEXT NOT NULL DEFAULT 'STARTING'
);

-- Seed default settings
INSERT OR IGNORE INTO application_setting (id, setting_key, setting_value) VALUES
    ('setting_download_directory', 'downloadDirectory', ''),
    ('setting_incomplete_directory', 'incompleteDirectory', ''),
    ('setting_completed_directory', 'completedDirectory', ''),
    ('setting_max_active_torrents', 'maxActiveTorrents', '2'),
    ('setting_max_connections_per_torrent', 'maxConnectionsPerTorrent', '8'),
    ('setting_download_bandwidth_limit', 'downloadBandwidthLimit', '0'),
    ('setting_upload_bandwidth_limit', 'uploadBandwidthLimit', '0'),
    ('setting_free_space_warning_threshold', 'freeSpaceWarningThreshold', '10737418240'),
    ('setting_download_token_lifetime_minutes', 'downloadTokenLifetimeMinutes', '60');
