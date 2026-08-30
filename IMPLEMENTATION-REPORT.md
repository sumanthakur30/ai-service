# AI service implementation report

## 1. Files created

- `D:\sugamFlow\ai-service\**` (Spring Boot service, Flyway, tests, Dockerfile, README)
- `D:\sugamFlow\docker-compose.ai.yml`
- `D:\sugamFlow\shop-management-ui\src\app\services\ai-api.service.ts`

## 2. Files modified

- `gateway-service/src/main/resources/application.properties` — route `/api/v1/ai/**` → `ai-service`
- `shop-management-ui` doctor pad + `shop-ai-features.ts`

## 3. APIs added (after gateway StripPrefix=2)

| Method | Path |
|---|---|
| GET | `/api/v1/ai/health` |
| POST | `/api/v1/ai/prescription/parse` |
| POST | `/api/v1/ai/prescription/improve` |
| POST | `/api/v1/ai/prescription/validate` |
| POST | `/api/v1/ai/patient-summary` |
| POST | `/api/v1/ai/lab-report/summary` |
| GET | `/api/v1/ai/medicine/search?q=` |
| GET | `/api/v1/ai/lab-test/search?q=` |
| POST | `/api/v1/ai/chat` |
| POST | `/api/v1/ai/chat/stream` |

## 4. Database migrations

- `V1__ai_core.sql` — `ai_configuration`, `ai_audit`, `ai_prompt_version`
- Table `flyway_schema_history_ai`

## 5. Environment variables

See README. Critical: `AI_ALLOW_EXTERNAL_PROVIDER=false`, `OLLAMA_BASE_URL`, `AI_MODEL=qwen3:8b`.

## 6. Docker

- Profile `ai` only. Default shop compose is unchanged.
- Ollama not published on 11434.

## 7. Security

- JWT via gateway; tenant/shop from gateway headers (body `shopId` must match).
- PHI only on local providers unless admin enables external.
- Audit stores hash, not full prompt/response.
- Reception chat blocked from owner financial keywords.
- Draft-only: `autoSaved` is always false. No prescription persist in ai-service.

## 8. Start Ollama

`ollama serve`

## 9. Download Qwen3

`ollama pull qwen3:8b`

or compose one-shot `ollama-pull-qwen3`.

## 10. Test Voice Prescription

Doctor Today → Start Voice Prescription → review AI Draft → Review & Save Prescription.

## 11. Existing functionality

- Prescription save still `POST /api/v1/sales-admin/prescriptions`.
- If Ollama is down, the doctor pad still works; voice falls back to client parse.
- No changes to auth, billing, stock, referrals, or Path Lab collect.
