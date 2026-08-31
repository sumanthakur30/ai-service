# ai-service

Self-hosted LLM adapter for SugamFlow. Default provider is **Ollama + qwen3:8b**.

Existing Doctor OPD, prescription save, billing, and tenant isolation are unchanged. AI only returns **drafts**. Nothing is saved until the doctor uses the existing **Review & Save Prescription** action.

## Bring-up sequence

1. `ollama serve` then `ollama pull qwen3:8b`
2. `mvn -f D:\sugamFlow\ai-service\pom.xml spring-boot:run` (or `scripts\start-ai-local.ps1`)
3. Restart **gateway** so `/api/v1/ai/**` is live (`GATEWAY_AI_URI=http://127.0.0.1:8102`)
4. Doctor Today → Start Voice Prescription → Accept catalog medicines → Review & Save

## Local run

1. Start Ollama and pull the model (one time, ~5GB):

```bash
ollama serve
ollama pull qwen3:8b
```

2. Start ai-service (H2 in-memory is the default if PostgreSQL is not set):

```bash
cd D:\sugamFlow\ai-service
mvn spring-boot:run
```

Health: `http://127.0.0.1:8102/ai/health`

3. Point gateway at the service (already on `feature/sept`):

`GATEWAY_AI_URI=http://127.0.0.1:8102`

Angular calls `POST /api/v1/ai/prescription/parse` through the gateway (JWT + `X-Tenant-Id` / `X-Shop-Id`).

## Docker

```bash
docker compose -f docker-compose.yml -f docker-compose.ai.yml --profile ai up -d
```

Ollama port **11434 is not published**. Do not expose it on EC2.

## Voice prescription test

1. Enable shop flag `voicePrescription` in Super Admin / shop AI features (optional — if AI is down the pad still works).
2. Open Doctor → Today → a visit.
3. Click **Start Voice Prescription**.
4. Say: `Patient has fever for three days. Give paracetamol 650 mg twice daily after food for five days. Do CBC and dengue test.`
5. Review the **AI Draft**. Accept fields. Save only via **Review & Save Prescription**.

Hindi/Hinglish example: `Patient ko teen din se bukhar hai, Dolo 650 din mein do baar khane ke baad five days aur CBC test kara dijiye.`

## Environment

| Variable | Default |
|---|---|
| `AI_PROVIDER` | `OLLAMA` |
| `AI_MODEL` | `qwen3:8b` |
| `OLLAMA_BASE_URL` | `http://127.0.0.1:11434` |
| `AI_ALLOW_EXTERNAL_PROVIDER` | `false` |
| `AI_ENABLED` | `true` |
| `AI_VOICE_PRESCRIPTION` | `true` |
| `AI_PURCHASE_BILL_OCR` | `true` |
| `AI_PRODUCT_MATCHING` | `true` |
| `AI_PURCHASE_BILL_OCR_MONTHLY` | `100` (ops/Super Admin; not a hard-coded plan) |
| `AI_PURCHASE_BILL_OCR_DAILY` | `0` (0 = no daily cap) |

Purchase bill analyze (business services call this; not the browser): `POST /ai/documents/purchase-bill/analyze`  
Usage: `GET /ai/usage?feature=AI_PURCHASE_BILL_OCR`  
Capabilities: `GET /ai/capabilities`

Set `AI_SERVICE_BASE_URL=http://127.0.0.1:8102` on **stock-service** so PO upload uses ai-service. Set `PROCUREMENT_OCR_ENFORCE_SUBSCRIPTION=true` to require shop module `AI_PURCHASE_BILL_OCR`.

Future providers (`OpenAiProvider`, `GeminiProvider`, `ClaudeProvider`) implement `AiProvider` and are selected with `AI_PROVIDER`. PHI is blocked on non-local providers unless `AI_ALLOW_EXTERNAL_PROVIDER=true`.
