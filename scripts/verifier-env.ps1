# verifier-env.ps1 : verifie que tous les outils de MedicaScan sont installes
$outils = [ordered]@{
    "Git"       = "git --version"
    "VS Code"   = "code --version"
    "Java"      = "java -version"
    "MySQL"     = "mysql --version"
    "Tesseract" = "tesseract --version"
    "Ollama"    = "ollama --version"
    "Flutter"   = "flutter --version"
}

$ok = 0
foreach ($nom in $outils.Keys) {
    $commande = $outils[$nom]
    $exe = $commande.Split(" ")[0]
    if (Get-Command $exe -ErrorAction SilentlyContinue) {
        # 2>&1 car certains outils (java) ecrivent leur version sur la sortie d'erreur
        $sortie = cmd /c "$commande 2>&1" | Select-Object -First 1
        Write-Host ("[OK]     {0,-10} {1}" -f $nom, $sortie) -ForegroundColor Green
        $ok++
    } else {
        Write-Host ("[ABSENT] {0,-10} commande '{1}' introuvable" -f $nom, $exe) -ForegroundColor Red
    }
}

# Service MySQL
$mysql = Get-Service -Name "MySQL*" -ErrorAction SilentlyContinue | Select-Object -First 1
if ($mysql -and $mysql.Status -eq "Running") {
    Write-Host "[OK]     Service MySQL demarre" -ForegroundColor Green
} else {
    Write-Host "[KO]     Service MySQL arrete ou absent" -ForegroundColor Red
}

# Serveur Ollama
try {
    $r = Invoke-WebRequest -Uri "http://localhost:11434" -UseBasicParsing -TimeoutSec 3
    Write-Host "[OK]     Serveur Ollama : $($r.Content)" -ForegroundColor Green
} catch {
    Write-Host "[KO]     Serveur Ollama injoignable : lancez l'application Ollama" -ForegroundColor Red
}

Write-Host ""
Write-Host "$ok / $($outils.Count) outils trouves."