# mesurer-scans.ps1 : protocole de mesure du module IA (etape 5.9)
# Envoie chaque image de images-test au backend N fois, puis produit :
#   docs\mesures\resultats-scans.csv  (un essai par ligne, ouvrable dans Excel)
#   docs\mesures\resume-rapport.md    (tableau + taux + materiel, a coller dans le rapport)
#
# Nommage des images : <medicament>-<ce que vous voulez>.jpg  (ex : doliprane-angle.jpg)
#   - le premier mot = medicament attendu ; "vide" = aucun medicament attendu
#   - condition = nom du sous-dossier (ex : images-test\photos\faible-lumiere\doliprane.jpg)
#     sinon "Synthetique" si le nom contient "synth", sinon "Photo"

param(
    [string]$BaseUrl      = "http://localhost:8081",
    [string]$UrlScan      = "/api/scans",       # a verifier dans Postman (requete "Scanner Doliprane")
    [string]$ChampFichier = "image",            # a verifier : cle du fichier dans Body > form-data
    [string]$Email        = "patient@medicascan.tn",
    [string]$MotDePasse   = "Patient123!",
    [string]$Dossier      = "",
    [int]$Repetitions     = 3
)

$ErrorActionPreference = "Stop"
if (-not $Dossier) { $Dossier = Join-Path $PSScriptRoot "..\images-test" }
$Dossier = (Resolve-Path $Dossier).Path
$sortie  = Join-Path $PSScriptRoot "..\docs\mesures"
New-Item -ItemType Directory -Force -Path $sortie | Out-Null

# ---------- 1. Connexion ----------
$corps = @{ email = $Email; motDePasse = $MotDePasse } | ConvertTo-Json
try {
    $login = Invoke-RestMethod -Uri "$BaseUrl/api/auth/login" -Method Post -ContentType "application/json" -Body $corps
} catch {
    Write-Host "Connexion impossible : $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "Verifiez que le backend tourne (port 8081) et que le compte $Email existe." -ForegroundColor Yellow
    exit 1
}
$token = $login.token
if (-not $token) { Write-Host "Le login n'a pas renvoye de token." -ForegroundColor Red; exit 1 }
Write-Host "Connecte en tant que $Email" -ForegroundColor Green

# ---------- 2. Images ----------
$images = @(Get-ChildItem $Dossier -Recurse -File -Include *.png, *.jpg, *.jpeg | Sort-Object FullName)
if ($images.Count -eq 0) { Write-Host "Aucune image dans $Dossier" -ForegroundColor Red; exit 1 }
Write-Host "$($images.Count) image(s) x $Repetitions essais" -ForegroundColor Cyan

# ---------- Outils ----------
function Trouver-Valeur($obj, [string[]]$noms) {
    if ($null -eq $obj) { return $null }
    if ($obj -is [System.Management.Automation.PSCustomObject]) {
        foreach ($p in $obj.PSObject.Properties) { if ($noms -contains $p.Name) { return $p.Value } }
        foreach ($p in $obj.PSObject.Properties) {
            $v = Trouver-Valeur $p.Value $noms
            if ($null -ne $v) { return $v }
        }
    } elseif ($obj -is [System.Array]) {
        foreach ($e in $obj) { $v = Trouver-Valeur $e $noms; if ($null -ne $v) { return $v } }
    }
    return $null
}

function Moyenne($valeurs) {
    $v = @($valeurs | Where-Object { $null -ne $_ -and "$_" -ne "" } | ForEach-Object { [double]$_ })
    if ($v.Count -eq 0) { return "" }
    return [math]::Round(($v | Measure-Object -Average).Average)
}

function Envoyer-Scan($fichier) {
    $type = if ($fichier.Extension -match "png") { "image/png" } else { "image/jpeg" }
    $chrono = [Diagnostics.Stopwatch]::StartNew()
    $brut = & curl.exe -s --max-time 300 -w "`n%{http_code}" `
        -H "Authorization: Bearer $token" `
        -F "$ChampFichier=@$($fichier.FullName);type=$type" `
        "$BaseUrl$UrlScan"
    $chrono.Stop()
    $lignes = @(($brut -join "`n") -split "`n")
    $code   = $lignes[-1].Trim()
    $texte  = if ($lignes.Count -gt 1) { $lignes[0..($lignes.Count - 2)] -join "`n" } else { "" }
    $json = $null
    try { $json = $texte | ConvertFrom-Json } catch { }
    return [PSCustomObject]@{ Code = $code; Texte = $texte; Json = $json; Ms = $chrono.ElapsedMilliseconds }
}

# ---------- 3. Echauffement (non compte : chargement du modele en memoire) ----------
Write-Host "Echauffement (premier appel, ignore)..." -ForegroundColor DarkGray
$null = Envoyer-Scan $images[0]

# ---------- 4. Mesures ----------
$essais = @()
foreach ($img in $images) {
    $base     = $img.BaseName.ToLower()
    $attendu  = ($base -split "[-_ 0-9]")[0]
    $parent   = $img.Directory.FullName
    $condition = if ($parent -ne $Dossier) { $img.Directory.Name }
                 elseif ($base -match "synth") { "Synthetique" }
                 else { "Photo" }

    for ($i = 1; $i -le $Repetitions; $i++) {
        Write-Host ("{0}  essai {1}/{2}..." -f $img.Name, $i, $Repetitions) -NoNewline
        $r = Envoyer-Scan $img

        $statut = Trouver-Valeur $r.Json @("statut", "status")
        $nom    = Trouver-Valeur $r.Json @("nomCommercial", "nomMedicament", "medicament", "nom")
        if ($nom -isnot [string] -and $null -ne $nom) { $nom = Trouver-Valeur $nom @("nomCommercial", "nom") }
        $score  = Trouver-Valeur $r.Json @("confiance", "score")
        $ocr    = Trouver-Valeur $r.Json @("dureeOcrMs")
        $ia     = Trouver-Valeur $r.Json @("dureeIaMs")
        $total  = Trouver-Valeur $r.Json @("dureeTotaleMs")

        if ($attendu -eq "vide") {
            $bon = ("$statut" -match "NON_RECONNU") -or ($r.Code -match "^4")
        } elseif ($nom) {
            $bon = "$nom" -match [regex]::Escape($attendu)
        } else {
            $bon = ($r.Code -match "^2") -and ($r.Texte -match [regex]::Escape($attendu))
        }

        $essais += [PSCustomObject]@{
            Image          = $img.Name
            Condition      = $condition
            Essai          = $i
            CodeHttp       = $r.Code
            Statut         = $statut
            MedicamentLu   = $nom
            Attendu        = $attendu
            BonMedicament  = if ($bon) { "Oui" } else { "Non" }
            Score          = $score
            OcrMs          = $ocr
            IaMs           = $ia
            TotalMs        = if ($total) { $total } else { $r.Ms }
        }
        $couleur = if ($bon) { "Green" } else { "Red" }
        Write-Host (" HTTP {0}  {1}  {2} ms" -f $r.Code, $(if ($bon) { "OK" } else { "KO" }), $r.Ms) -ForegroundColor $couleur
    }
}

$csv = Join-Path $sortie "resultats-scans.csv"
$essais | Export-Csv -Path $csv -Delimiter ";" -Encoding UTF8 -NoTypeInformation

# ---------- 5. Resume ----------
$lignesTableau = @()
foreach ($g in ($essais | Group-Object Image)) {
    $e = $g.Group
    $statutMajo = ($e | Group-Object Statut | Sort-Object Count -Descending | Select-Object -First 1).Name
    $nbBons = @($e | Where-Object { $_.BonMedicament -eq "Oui" }).Count
    $lignesTableau += "| {0} | {1} | {2} | {3}/{4} | {5} | {6} | {7} | {8} |" -f `
        $g.Name, $e[0].Condition, $statutMajo, $nbBons, $e.Count,
        (Moyenne ($e | ForEach-Object Score)), (Moyenne ($e | ForEach-Object OcrMs)),
        (Moyenne ($e | ForEach-Object IaMs)), (Moyenne ($e | ForEach-Object TotalMs))
}

$nbTotal = $essais.Count
$nbBons  = @($essais | Where-Object { $_.BonMedicament -eq "Oui" }).Count
$taux    = [math]::Round(100 * $nbBons / $nbTotal, 1)
$ok      = $essais | Where-Object { $_.CodeHttp -match "^2" }

$cpu = (Get-CimInstance Win32_Processor | Select-Object -First 1).Name.Trim()
$ram = [math]::Round((Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory / 1GB)
$gpu = (Get-CimInstance Win32_VideoController | ForEach-Object Name) -join ", "

$md = @(
    "# Mesures du module IA - $(Get-Date -Format 'dd/MM/yyyy HH:mm')",
    "",
    "Protocole : $($images.Count) image(s), $Repetitions scans par image, premier appel (chargement du modele) ignore.",
    "",
    "| Image | Conditions | Statut | Bon medicament ? | Score | OCR (ms) | IA (ms) | Total (ms) |",
    "|---|---|---|---|---|---|---|---|"
) + $lignesTableau + @(
    "",
    "**Taux de reconnaissance** : $nbBons / $nbTotal = **$taux %**",
    "",
    "**Temps moyens (scans reussis)** : OCR $(Moyenne ($ok | ForEach-Object OcrMs)) ms, IA $(Moyenne ($ok | ForEach-Object IaMs)) ms, total $(Moyenne ($ok | ForEach-Object TotalMs)) ms",
    "",
    "**Materiel** : $cpu, $ram Go de RAM, carte graphique : $gpu"
)
$mdFichier = Join-Path $sortie "resume-rapport.md"
$md | Set-Content -Path $mdFichier -Encoding UTF8

Write-Host ""
$md | ForEach-Object { Write-Host $_ }
Write-Host ""
Write-Host "Fichiers crees :" -ForegroundColor Green
Write-Host "  $csv"
Write-Host "  $mdFichier"