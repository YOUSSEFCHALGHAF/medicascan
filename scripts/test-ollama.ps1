# test-ollama.ps1 : envoie un texte OCR bruite au LLM local et recupere un JSON
param(
    [string]$Modele   = "llama3.1:8b",
    [string]$TexteOcr = "D0LIPRANE 1OOO mg Parac3tamol comprimes boite de 8 SANOFI voie orale"
)

# 1. Le prompt (sans accents pour eviter les soucis d'encodage de PowerShell 5)
$prompt = @"
Tu es un assistant pharmaceutique. Voici le texte lu par OCR sur l'emballage d'un medicament.
Il peut contenir des erreurs de lecture (0 au lieu de O, 3 au lieu de e, etc.).
Reponds UNIQUEMENT en JSON avec les cles :
nomCommercial, dci, dosage, forme, laboratoire, confiance (nombre entre 0 et 1).
Si une information est absente, mets null. N'invente rien.
Texte OCR : "$TexteOcr"
"@

# 2. Le corps de la requete HTTP
$corps = @{
    model   = $Modele
    prompt  = $prompt
    format  = "json"            # force une reponse JSON valide
    stream  = $false            # reponse en un seul bloc
    options = @{ temperature = 0 }  # reponses stables et reproductibles
} | ConvertTo-Json -Depth 3

$octets = [System.Text.Encoding]::UTF8.GetBytes($corps)

# 3. Appel de l'API Ollama + mesure du temps
$debut = Get-Date
$rep = Invoke-RestMethod -Uri "http://localhost:11434/api/generate" `
                         -Method Post -Body $octets `
                         -ContentType "application/json; charset=utf-8"
$duree = [math]::Round(((Get-Date) - $debut).TotalSeconds, 1)

# 4. Affichage
Write-Host "Reponse brute du modele :" -ForegroundColor Cyan
$rep.response

$med = $rep.response | ConvertFrom-Json
Write-Host ""
Write-Host "Nom        : $($med.nomCommercial)"
Write-Host "DCI        : $($med.dci)"
Write-Host "Dosage     : $($med.dosage)"
Write-Host "Forme      : $($med.forme)"
Write-Host "Labo       : $($med.laboratoire)"
Write-Host "Confiance  : $($med.confiance)"
Write-Host "Temps      : $duree s" -ForegroundColor Yellow