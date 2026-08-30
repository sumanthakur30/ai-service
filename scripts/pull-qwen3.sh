#!/usr/bin/env bash
set -euo pipefail
OLLAMA_HOST="${OLLAMA_HOST:-http://127.0.0.1:11434}"
MODEL="${AI_MODEL:-qwen3:8b}"
echo "Pulling ${MODEL} via ${OLLAMA_HOST}"
curl -fsS "${OLLAMA_HOST}/api/pull" -d "{\"name\":\"${MODEL}\"}"
echo
echo "Done. Health: ${OLLAMA_HOST}/api/tags"
