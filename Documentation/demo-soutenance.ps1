# Aides pour les démonstrations de la soutenance (voir les fichiers Scenario_*.md).
# À lancer depuis la racine du projet, dans chaque nouvelle fenêtre PowerShell :
#   .\Documentation\demo-soutenance.ps1
# Les commandes sont globales : elles restent disponibles après la fin du script.

$racine = Split-Path -Parent $PSScriptRoot
$global:OralTrainRealm = Get-Content "$racine\Backend\keycloak\OralTrainRealm-realm.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$global:OralTrainEntetes = @{}
$global:OralTrainCompte = 'rim'
$global:OralTrainExpiration = [datetime]::MinValue

# Demande un jeton à Keycloak avec un compte de démonstration, et le copie pour le bouton « Authorize » de Swagger.
# Un jeton dure 5 minutes. Les commandes Show-… le renouvellent seules ; dans Swagger, il faut coller le nouveau.
function global:Get-Jeton {
    param([ValidateSet('sarra', 'cherif', 'rim', 'baha')][string]$Compte = 'rim', [switch]$SansCopie)
    $corps = @{
        grant_type    = 'password'
        client_id     = 'gateway'
        client_secret = ($global:OralTrainRealm.clients | Where-Object clientId -eq 'gateway').secret
        username      = $Compte
        password      = ($global:OralTrainRealm.users | Where-Object username -eq $Compte).credentials[0].value
    }
    $reponse = Invoke-RestMethod -Method Post -Uri 'http://localhost:8099/realms/OralTrainRealm/protocol/openid-connect/token' -Body $corps
    $global:OralTrainEntetes = @{ Authorization = "Bearer $($reponse.access_token)" }
    $global:OralTrainCompte = $Compte
    $global:OralTrainExpiration = (Get-Date).AddSeconds($reponse.expires_in - 20)
    if ($SansCopie) { return }
    $reponse.access_token | Set-Clipboard
    Write-Host "Jeton de $Compte copié (valable $([int]($reponse.expires_in / 60)) minutes)." -ForegroundColor Green
}

# Demande un nouveau jeton pour le même compte quand il manque ou a expiré.
function global:Update-Jeton {
    if ((Get-Date) -lt $global:OralTrainExpiration) { return }
    Get-Jeton $global:OralTrainCompte -SansCopie
    Write-Host "(jeton de $global:OralTrainCompte demandé automatiquement)" -ForegroundColor DarkGray
}

# Appelle la Gateway plusieurs fois et montre quelle instance de content-service a répondu.
function global:Show-Repartition {
    param([int]$Appels = 20)
    Update-Jeton
    $ports = foreach ($i in 1..$Appels) {
        try {
            $port = (Invoke-RestMethod -Uri 'http://localhost:8090/api/content/hello' -Headers $global:OralTrainEntetes -TimeoutSec 20).port
        } catch {
            $port = "erreur $([int]$_.Exception.Response.StatusCode)"
        }
        Write-Host "$port " -NoNewline
        $port
    }
    Write-Host ''
    $ports | Group-Object | Sort-Object Name | ForEach-Object { Write-Host ("  {0} : {1} appel(s)" -f $_.Name, $_.Count) -ForegroundColor Cyan }
}

# Affiche le code HTTP d'un appel et le message d'erreur du service, avec ou sans jeton.
function global:Show-Code {
    param([string]$Url, [string]$Methode = 'GET', [string]$Corps, [switch]$SansJeton)
    $appel = @{ Method = $Methode; Uri = $Url; UseBasicParsing = $true; TimeoutSec = 20 }
    if (-not $SansJeton) { Update-Jeton; $appel.Headers = $global:OralTrainEntetes }
    if ($Corps) {
        $appel.Body = [Text.Encoding]::UTF8.GetBytes($Corps)
        $appel.ContentType = 'application/json; charset=utf-8'
    }
    $message = ''
    try {
        $code = (Invoke-WebRequest @appel).StatusCode
    } catch {
        $reponse = $_.Exception.Response
        if (-not $reponse) { Write-Host "$Methode $Url -> pas de réponse" -ForegroundColor Red; return }
        $code = [int]$reponse.StatusCode
        try {
            $flux = $reponse.GetResponseStream()
            if ($flux.CanSeek) { $flux.Position = 0 }
            $message = ((New-Object IO.StreamReader($flux, [Text.Encoding]::UTF8)).ReadToEnd() | ConvertFrom-Json).detail
        } catch { }
    }
    Write-Host "$Methode $Url -> $code" -ForegroundColor Cyan
    if ($message) { Write-Host "  $message" }
}

Write-Host 'Commandes : Get-Jeton rim | Show-Repartition | Show-Code <url> [-Methode POST] [-Corps <json>] [-SansJeton]'
