CREATE INDEX IF NOT EXISTS ix_ai_audit_shop_feature_status_ts
    ON ai_audit (shop_id, feature, status, request_timestamp);

INSERT INTO ai_prompt_version (prompt_key, version, body, active)
SELECT 'purchase-bill-extraction',
       'v1',
       'Extract a supplier purchase bill into structured JSON. Do not invent line items. Do not post inventory.',
       TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM ai_prompt_version
    WHERE prompt_key = 'purchase-bill-extraction' AND version = 'v1'
);
