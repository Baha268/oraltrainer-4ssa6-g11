$ErrorActionPreference = "Continue"
$repoRoot = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$binDir = Join-Path $repoRoot "monitoring\bin"
$logDir = Join-Path $repoRoot "logs"
New-Item -ItemType Directory -Path $logDir -Force | Out-Null

# 1. Start notification-service (NestJS :8088) if not already listening
if (-not (Get-NetTCPConnection -LocalPort 8088 -State Listen -ErrorAction SilentlyContinue)) {
    $env:PORT = "8088"
    $env:EUREKA_ENABLED = "true"
    Start-Process -FilePath "node" `
        -ArgumentList "`"$repoRoot\Backend\notification-service\dist\main.js`"" `
        -WorkingDirectory "$repoRoot\Backend\notification-service" `
        -RedirectStandardOutput "$logDir\notification-service.log" `
        -RedirectStandardError "$logDir\notification-service-err.log" `
        -WindowStyle Hidden | Out-Null
    Write-Host " -> notification-service (NestJS) démarré sur http://localhost:8088" -ForegroundColor Green
}

# 2. Start Prometheus (:9090) if not already listening
if (-not (Get-NetTCPConnection -LocalPort 9090 -State Listen -ErrorAction SilentlyContinue)) {
    $promExe = Get-ChildItem $binDir -Recurse -Filter "prometheus.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($promExe) {
        Start-Process -FilePath $promExe.FullName `
            -ArgumentList "--config.file=`"$repoRoot\monitoring\prometheus\prometheus-local.yml`" --storage.tsdb.path=`"$binDir\prom_data`" --web.listen-address=:9090" `
            -WorkingDirectory $promExe.DirectoryName `
            -RedirectStandardOutput "$logDir\prometheus.log" `
            -RedirectStandardError "$logDir\prometheus-err.log" `
            -WindowStyle Hidden | Out-Null
        Write-Host " -> Prometheus démarré sur http://localhost:9090/targets" -ForegroundColor Green
    }
}

# 3. Start Grafana (:3000) if not already listening
if (-not (Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue)) {
    $grafExe = Get-ChildItem $binDir -Recurse -Filter "grafana-server.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($grafExe) {
        $grafHome = $grafExe.Directory.Parent.FullName
        $localProv = "$binDir\grafana_provisioning"
        New-Item -ItemType Directory -Path "$localProv\datasources" -Force | Out-Null
        New-Item -ItemType Directory -Path "$localProv\dashboards" -Force | Out-Null
        $utf8NoBom = New-Object System.Text.UTF8Encoding($false)

        $dsLocal = @"
apiVersion: 1
datasources:
  - name: Prometheus
    uid: prometheus
    type: prometheus
    access: proxy
    url: http://localhost:9090
    isDefault: true
    editable: true
"@
        [System.IO.File]::WriteAllText("$localProv\datasources\datasource.yml", $dsLocal, $utf8NoBom)

        $dbLocal = @"
apiVersion: 1
providers:
  - name: 'OralTrain Dashboards'
    orgId: 1
    folder: 'OralTrain'
    type: file
    disableDeletion: false
    editable: true
    options:
      path: $($localProv -replace '\\','/')/dashboards
"@
        [System.IO.File]::WriteAllText("$localProv\dashboards\dashboard.yml", $dbLocal, $utf8NoBom)
        Copy-Item "$repoRoot\monitoring\grafana\provisioning\dashboards\oraltrain-overview.json" "$localProv\dashboards\oraltrain-overview.json" -Force

        $env:GF_PATHS_PROVISIONING = $localProv
        $env:GF_SECURITY_ADMIN_USER = "admin"
        $env:GF_SECURITY_ADMIN_PASSWORD = "admin"
        $env:GF_AUTH_ANONYMOUS_ENABLED = "true"
        $env:GF_AUTH_ANONYMOUS_ORG_ROLE = "Admin"
        Start-Process -FilePath $grafExe.FullName `
            -ArgumentList "--homepath `"$grafHome`"" `
            -WorkingDirectory $grafHome `
            -RedirectStandardOutput "$logDir\grafana.log" `
            -RedirectStandardError "$logDir\grafana-err.log" `
            -WindowStyle Hidden | Out-Null
        Write-Host " -> Grafana démarré sur http://localhost:3000/d/oraltrain-overview" -ForegroundColor Green
    }
}
