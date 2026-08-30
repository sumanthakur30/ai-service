# Sequence: Ollama -> model pull -> ai-service (port 8102)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot\..

if (-not (Get-Command ollama -ErrorAction SilentlyContinue)) {
  Write-Host "Install Ollama from https://ollama.com then re-run."
  exit 1
}

Start-Process ollama -ArgumentList 'serve' -WindowStyle Hidden
Start-Sleep -Seconds 2
$env:AI_MODEL = $env:AI_MODEL
if (-not $env:AI_MODEL) { $env:AI_MODEL = 'qwen3:8b' }
Write-Host "Pulling $($env:AI_MODEL) (skip if already present)..."
ollama pull $env:AI_MODEL

Write-Host "Starting ai-service on :8102"
mvn -q spring-boot:run
