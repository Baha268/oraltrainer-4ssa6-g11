$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$logDir = Join-Path $repoRoot "logs"
New-Item -ItemType Directory -Path $logDir -Force | Out-Null

# Mode développement : les services Spring tournent en local (H2), l'infrastructure dans Docker.
# Pour toute la plateforme dans Docker : docker compose up -d --build
. "$repoRoot\monitoring\processus-oraltrain.ps1"
Stop-OralTrainProcess -RepoRoot $repoRoot
Start-Sleep -Seconds 1

$ports = @(8761, 8888, 8090, 18091, 8092, 8082, 8083, 8084, 8085, 8086, 8088, 8089)
$busy = @(Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object { $ports -contains $_.LocalPort } | Select-Object -ExpandProperty LocalPort -Unique | Sort-Object)
if ($busy.Count -gt 0) {
    Write-Host "Ports déjà utilisés : $($busy -join ', ')" -ForegroundColor Red
    Write-Host "Si la plateforme tourne dans Docker, arrêtez-la d'abord : docker compose stop"
    exit 1
}

# Recherche automatique de Java 17+
$javaExe = "java"
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $javaExe = "$env:JAVA_HOME\bin\java.exe"
} elseif (Test-Path "C:\Users\user\.jdks\ms-17.0.20.1\bin\java.exe") {
    $javaExe = "C:\Users\user\.jdks\ms-17.0.20.1\bin\java.exe"
} elseif (Test-Path "C:\Users\user\.jdks\jbrsdk_jcef-17.0.14\bin\java.exe") {
    $javaExe = "C:\Users\user\.jdks\jbrsdk_jcef-17.0.14\bin\java.exe"
}

Write-Host "=== [1/4] Vérification des livrables (.jar et NestJS dist) ===" -ForegroundColor Cyan
$javaServices = @(
    "eureka-server",
    "config-server",
    "api-gateway",
    "user-service",
    "content-service",
    "recording-service",
    "simulation-service",
    "feedback-service",
    "progress-service",
    "classroom-service"
)

foreach ($svc in $javaServices) {
    $jarPath = Join-Path $repoRoot "Backend\$svc\target\$svc-1.0.0.jar"
    $svcDir = Join-Path $repoRoot "Backend\$svc"
    $newest = Get-ChildItem "$svcDir\src\main", "$svcDir\pom.xml" -Recurse -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    # Recompiler aussi quand les sources sont plus récentes que le .jar
    if (-not (Test-Path $jarPath) -or (Get-Item $jarPath).LastWriteTime -lt $newest.LastWriteTime) {
        Write-Host "Compilation de $svc..." -ForegroundColor Yellow
        Push-Location $svcDir
        try {
            .\mvnw.cmd -B -DskipTests package
        } finally {
            Pop-Location
        }
    }
}

$nestMain = Join-Path $repoRoot "Backend\notification-service\dist\main.js"
if (-not (Test-Path $nestMain)) {
    Write-Host "Compilation de notification-service (NestJS)..." -ForegroundColor Yellow
    $env:NODE_OPTIONS = "--use-system-ca"
    Push-Location (Join-Path $repoRoot "Backend\notification-service")
    try {
        if (-not (Test-Path "node_modules")) { npm install --no-audit --no-fund }
        npm run build
    } finally {
        Pop-Location
    }
}

Write-Host "=== Infrastructure Docker : Keycloak (:8099), RabbitMQ (:5673), MongoDB (:27018) ===" -ForegroundColor Cyan
Push-Location $repoRoot
try {
    docker compose up -d --wait keycloak rabbitmq mongodb
    if ($LASTEXITCODE -ne 0) { throw "Docker Compose n'a pas pu démarrer l'infrastructure (Docker Desktop est-il lancé ?)" }
} finally {
    Pop-Location
}
$env:SPRING_RABBITMQ_PORT = "5673"
$env:RABBITMQ_URL = "amqp://guest:guest@127.0.0.1:5673"
$env:MONGODB_URI = "mongodb://127.0.0.1:27018/notification_db"

$jvmOpts = @("-Xms64m", "-Xmx256m", "-XX:+UseG1GC", "-XX:TieredStopAtLevel=1")

Write-Host "=== [2/4] Démarrage de Eureka Server (:8761) ===" -ForegroundColor Cyan
Start-Process -FilePath $javaExe `
    -ArgumentList ($jvmOpts + @("-jar", "`"$repoRoot\Backend\eureka-server\target\eureka-server-1.0.0.jar`"", "--eureka.server.response-cache-update-interval-ms=3000")) `
    -WorkingDirectory "$repoRoot\Backend\eureka-server" `
    -RedirectStandardOutput "$logDir\eureka-server.log" `
    -RedirectStandardError "$logDir\eureka-server-err.log" `
    -WindowStyle Hidden | Out-Null

for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 1
    try {
        if ((Invoke-WebRequest -Uri "http://localhost:8761" -UseBasicParsing -TimeoutSec 2).StatusCode -eq 200) {
            Write-Host " -> Eureka Server prêt sur http://localhost:8761/" -ForegroundColor Green
            break
        }
    } catch {}
}

Write-Host "=== [3/4] Démarrage des microservices + Load Balancer (2 ports content-service) + API Gateway ===" -ForegroundColor Cyan
$clients = @(
    @{ Name = "config-server";      Args = @();                        Suffix = "" },
    @{ Name = "user-service";       Args = @("--server.port=18091");    Suffix = "" },
    @{ Name = "content-service";    Args = @();                        Suffix = "" },
    @{ Name = "content-service";    Args = @("--server.port=8092");    Suffix = "-8092" },
    @{ Name = "recording-service";  Args = @();                        Suffix = "" },
    @{ Name = "simulation-service"; Args = @();                        Suffix = "" },
    @{ Name = "progress-service";   Args = @();                        Suffix = "" },
    @{ Name = "feedback-service";   Args = @();                        Suffix = "" },
    @{ Name = "classroom-service";  Args = @();                        Suffix = "" },
    @{ Name = "api-gateway";        Args = @();                        Suffix = "" }
)

foreach ($c in $clients) {
    $s = $c.Name
    $sfx = $c.Suffix
    $allArgs = $jvmOpts + @("-jar", "`"$repoRoot\Backend\$s\target\$s-1.0.0.jar`"", "--eureka.client.initial-instance-info-replication-interval-seconds=4", "--eureka.client.registry-fetch-interval-seconds=5", "--eureka.instance.ip-address=127.0.0.1", "--eureka.instance.prefer-ip-address=true") + $c.Args
    Start-Process -FilePath $javaExe `
        -ArgumentList $allArgs `
        -WorkingDirectory "$repoRoot\Backend\$s" `
        -RedirectStandardOutput "$logDir\$s$sfx.log" `
        -RedirectStandardError "$logDir\$s$sfx-err.log" `
        -WindowStyle Hidden | Out-Null
    Write-Host " -> Lancé : $s$sfx"
    Start-Sleep -Milliseconds 800
}

Write-Host "=== [4/4] Démarrage de NestJS (:8088), Prometheus (:9090) et Grafana (:3000) ===" -ForegroundColor Cyan
& "$repoRoot\monitoring\start-monitoring.ps1"

Write-Host ""
Write-Host "Stack OralTrain démarrée à 100 % ! Attendez ~15 secondes puis ouvrez :" -ForegroundColor Green
Write-Host " - Eureka Dashboard : http://localhost:8761/"
Write-Host " - Frontend         : cd Frontend\oraltrain-angular ; npm start  puis http://localhost:4200"
Write-Host " - Load Balancer    : GET http://localhost:8090/api/content/hello avec un jeton (8082 ou 8092)"
Write-Host " - Prometheus       : http://localhost:9090/targets"
Write-Host " - Grafana          : http://localhost:3000/d/oraltrain-overview"
