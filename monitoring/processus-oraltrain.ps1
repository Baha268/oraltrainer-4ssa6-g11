# Processus lancés depuis ce dépôt (java, node, prometheus, grafana), reconnus par leur ligne de commande.
# On ne se fie pas aux ports : quand la plateforme tourne dans Docker, c'est Docker Desktop qui les tient.
function Get-OralTrainProcess {
    param([string]$RepoRoot)
    $names = @("java.exe", "node.exe", "prometheus.exe", "grafana.exe", "grafana-server.exe")
    $dirs = @("$RepoRoot\Backend\", "$RepoRoot\monitoring\bin\")
    Get-CimInstance Win32_Process | Where-Object {
        $p = $_
        ($names -contains $p.Name) -and $p.CommandLine -and
        ($dirs | Where-Object { $p.CommandLine.IndexOf($_, [StringComparison]::OrdinalIgnoreCase) -ge 0 })
    }
}

function Stop-OralTrainProcess {
    param([string]$RepoRoot)
    foreach ($p in @(Get-OralTrainProcess -RepoRoot $RepoRoot)) {
        Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
        Write-Host " -> $($p.Name) arrêté (PID $($p.ProcessId))"
    }
}
