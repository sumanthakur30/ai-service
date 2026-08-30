CREATE TABLE IF NOT EXISTS ai_configuration (
    id BIGSERIAL PRIMARY KEY,
    shop_id VARCHAR(100),
    ai_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    provider VARCHAR(40) NOT NULL DEFAULT 'OLLAMA',
    model VARCHAR(120) NOT NULL DEFAULT 'qwen3:8b',
    voice_prescription_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    patient_summary_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    lab_report_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    chat_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    allow_external_provider BOOLEAN NOT NULL DEFAULT FALSE,
    match_confidence_threshold NUMERIC(4, 3) NOT NULL DEFAULT 0.750,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_ai_configuration_shop ON ai_configuration (shop_id);

CREATE TABLE IF NOT EXISTS ai_prompt_version (
    id BIGSERIAL PRIMARY KEY,
    prompt_key VARCHAR(80) NOT NULL,
    version VARCHAR(40) NOT NULL,
    body TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_ai_prompt_key_version ON ai_prompt_version (prompt_key, version);

CREATE TABLE IF NOT EXISTS ai_audit (
    id BIGSERIAL PRIMARY KEY,
    shop_id VARCHAR(100),
    branch_id BIGINT,
    user_id VARCHAR(120),
    role VARCHAR(80),
    feature VARCHAR(80) NOT NULL,
    provider VARCHAR(40),
    model VARCHAR(120),
    prompt_version VARCHAR(40),
    request_timestamp TIMESTAMP NOT NULL,
    response_timestamp TIMESTAMP,
    duration_ms BIGINT,
    status VARCHAR(40) NOT NULL,
    error_code VARCHAR(80),
    token_usage INTEGER,
    request_hash VARCHAR(64)
);

CREATE INDEX IF NOT EXISTS ix_ai_audit_shop_ts ON ai_audit (shop_id, request_timestamp DESC);

INSERT INTO ai_prompt_version (prompt_key, version, body, active) VALUES
('prescription-extraction', 'v1', 'Extract a structured prescription draft from the doctor''s speech. Do not diagnose. Do not invent medicines or lab tests. Return JSON only.', TRUE),
('patient-summary', 'v1', 'Summarize only facts present in the supplied records. Separate confirmed facts from interpretation. Do not fabricate history.', TRUE),
('lab-report', 'v1', 'Summarize lab numbers. Flag abnormal/critical values. Do not diagnose disease.', TRUE),
('medicine-matching', 'v1', 'Normalize spoken medicine names for catalog search. Do not invent products.', TRUE),
('general-assistant', 'v1', 'Help with SugamFlow workflows. Never reveal data from another shop. Never invent financial figures.', TRUE)
;
