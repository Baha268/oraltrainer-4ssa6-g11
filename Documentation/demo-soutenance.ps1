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
# -Detail affiche aussi la réponse JSON.
function global:Show-Code {
    param([string]$Url, [string]$Methode = 'GET', [string]$Corps, [switch]$SansJeton, [switch]$Detail)
    $appel = @{ Method = $Methode; Uri = $Url; UseBasicParsing = $true; TimeoutSec = 20 }
    if (-not $SansJeton) { Update-Jeton; $appel.Headers = $global:OralTrainEntetes }
    if ($Corps) {
        $appel.Body = [Text.Encoding]::UTF8.GetBytes($Corps)
        $appel.ContentType = 'application/json; charset=utf-8'
    }
    $message = ''
    try {
        $recu = Invoke-WebRequest @appel
        $code = $recu.StatusCode
        if ($Detail) { $message = ConvertTo-Json -Depth 6 -InputObject ([Text.Encoding]::UTF8.GetString($recu.RawContentStream.ToArray()) | ConvertFrom-Json) }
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

# Range dans $Cherif le numéro du compte de démonstration « cherif ». Le premier appel crée son profil,
# comme une première connexion. Ce numéro change d'un PC à l'autre.
function global:Find-Cherif {
    $compte = $global:OralTrainCompte
    Get-Jeton cherif -SansCopie
    $global:Cherif = (Invoke-RestMethod 'http://localhost:8090/api/users/me' -Headers $global:OralTrainEntetes).id
    Get-Jeton $compte -SansCopie
}

# Envoie un fichier audio comme le fait l'application, et montre le résultat de l'analyse.
# Sans -Apprenant, la réponse est celle du compte « cherif ».
# Exemple : Send-Audio .\Documentation\Audio\reponse-fr.wav -Texte "Je pense que..."
function global:Send-Audio {
    param([string]$Fichier, [int]$Exercice = 1, [int]$Apprenant, [string]$Texte, [string]$Type = 'audio/wav')
    Update-Jeton
    if (-not $Apprenant) {
        if (-not $global:Cherif) { Find-Cherif }
        $Apprenant = $global:Cherif
    }
    $chemin = (Resolve-Path $Fichier).Path
    $options = @('-s', '-w', '\n%{http_code}', '-H', "Authorization: $($global:OralTrainEntetes.Authorization)",
        '-F', "userId=$Apprenant", '-F', "exerciseId=$Exercice", '-F', 'langue=fr', '-F', "audio=@$chemin;type=$Type")
    $brouillon = $null
    if ($Texte) {
        # Le texte passe par un fichier : les accents restent corrects
        $brouillon = [IO.Path]::GetTempFileName()
        [IO.File]::WriteAllText($brouillon, $Texte, (New-Object Text.UTF8Encoding $false))
        $options += @('-F', "transcription=<$brouillon")
    }
    $sortie = [IO.Path]::GetTempFileName()
    try {
        $code = (& curl.exe @options -o $sortie 'http://localhost:8090/api/recordings/upload' | Out-String).Trim()
        $r = [IO.File]::ReadAllText($sortie, [Text.Encoding]::UTF8) | ConvertFrom-Json
    } finally {
        Remove-Item $sortie
        if ($brouillon) { Remove-Item $brouillon }
    }
    Write-Host "Envoi de $(Split-Path $chemin -Leaf) -> $code" -ForegroundColor Cyan
    if ($r.detail) { Write-Host "  $($r.detail)"; return }
    Write-Host "  enregistrement n° $($r.id), statut $($r.statut), $($r.dureeSec) s"
    if ($r.derniereErreur) { Write-Host "  $($r.derniereErreur)" -ForegroundColor Yellow }
    if ($r.analyseVocale) {
        $a = $r.analyseVocale
        Write-Host "  débit $($a.debitMotsParMin) mots/min, $($a.nbPauses) pauses, voix $($a.hauteurMoyenneHz) Hz (variation $($a.variationHauteur))"
        Write-Host "  fluidité $($a.scoreFluidite)/20, intonation $($a.scoreIntonation)/20"
    }
}

# Montre les messages en attente et les consommateurs de chaque file RabbitMQ.
function global:Show-Files {
    docker exec oraltrain-rabbitmq rabbitmqctl -q list_queues name messages_ready consumers | Sort-Object | ForEach-Object {
        $c = $_ -split '\s+'
        if ($c[0] -ne 'name') { Write-Host ('  {0,-34} {1} en attente, {2} consommateur(s)' -f $c[0], $c[1], $c[2]) }
    }
}

# Remet à zéro le compte de démonstration « cherif » (et lui seul) : réponses, feedbacks, examens,
# progression et notifications. Son profil et son inscription dans une classe sont conservés.
function global:Reset-Cherif {
    Find-Cherif
    Get-Jeton rim -SansCopie
    $entetes = $global:OralTrainEntetes
    $api = 'http://localhost:8090/api'
    foreach ($type in 'feedbacks', 'recordings', 'simulations', 'notifications') {
        $liste = @((Invoke-RestMethod "$api/${type}?userId=$global:Cherif" -Headers $entetes) | Where-Object { $_.userId -eq $global:Cherif })
        foreach ($element in $liste) { Invoke-RestMethod "$api/$type/$($element.id)" -Method Delete -Headers $entetes | Out-Null }
        Write-Host ('  {0,-14} {1} supprimé(s)' -f $type, $liste.Count)
    }
    try {
        Invoke-RestMethod "$api/progress/$global:Cherif" -Method Delete -Headers $entetes | Out-Null
        Write-Host '  progression    remise à zéro'
    } catch {
        Write-Host '  progression    déjà vide'
    }
    Write-Host "Compte cherif prêt (apprenant n° $global:Cherif)." -ForegroundColor Cyan
}

Write-Host 'Commandes : Get-Jeton rim | Show-Code <url> | Show-Repartition | Send-Audio <fichier> | Show-Files | Reset-Cherif'
