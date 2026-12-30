$ErrorActionPreference = "Continue"
$repoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "Arrêt des services OralTrain..." -ForegroundColor Yellow
. "$repoRoot\monitoring\processus-oraltrain.ps1"
Stop-OralTrainProcess -RepoRoot $repoRoot

try {
    cmd /c "docker info >nul 2>&1"
    if ($LASTEXITCODE -eq 0) {
        Push-Location $repoRoot
        # Les données restent dans les volumes ; "docker compose down -v" les effacerait
        docker compose -f docker-compose.yml -f docker-compose.monitoring.yml stop
        Pop-Location
    }
} catch {}

Write-Host "Tous les services OralTrain ont été arrêtés." -ForegroundColor Green
