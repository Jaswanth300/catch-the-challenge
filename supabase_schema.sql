-- Run this once in Supabase Dashboard -> SQL Editor -> New Query

CREATE TABLE IF NOT EXISTS ctc_users (
    username TEXT PRIMARY KEY,
    role TEXT NOT NULL,
    provider TEXT NOT NULL DEFAULT 'LOCAL',
    salt_hex TEXT NOT NULL,
    hash_hex TEXT NOT NULL,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS ctc_sessions (
    session_id TEXT PRIMARY KEY,
    candidate_name TEXT NOT NULL,
    register_no TEXT NOT NULL,
    composite_cq DOUBLE PRECISION NOT NULL,
    percentile INTEGER NOT NULL,
    duration_ms BIGINT NOT NULL,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS ctc_trials (
    id BIGSERIAL PRIMARY KEY,
    session_id TEXT NOT NULL REFERENCES ctc_sessions(session_id) ON DELETE CASCADE,
    paradigm TEXT NOT NULL,
    condition TEXT NOT NULL,
    correct BOOLEAN NOT NULL,
    rt_ms DOUBLE PRECISION NOT NULL,
    timed_out BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS ctc_audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor TEXT NOT NULL,
    action TEXT NOT NULL,
    detail TEXT NOT NULL,
    created_at TEXT NOT NULL
);
