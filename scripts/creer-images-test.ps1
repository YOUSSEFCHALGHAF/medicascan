# creer-images-test.ps1 : genere des images d'emballage synthetiques pour tester l'OCR
Add-Type -AssemblyName System.Drawing

$dossier = "D:\les projets\medicascan\application mobile\medicascan\images-test"
New-Item -ItemType Directory -Force -Path $dossier | Out-Null

function Nouvelle-Boite([string]$fichier, [string[]]$lignes) {
    $image = New-Object System.Drawing.Bitmap 1400, 800
    $g = [System.Drawing.Graphics]::FromImage($image)
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $g.Clear([System.Drawing.Color]::White)

    $grandePolice = New-Object System.Drawing.Font("Arial", 72, [System.Drawing.FontStyle]::Bold)
    $petitePolice = New-Object System.Drawing.Font("Arial", 40)

    # Premiere ligne = nom commercial en grand, les autres en dessous
    $g.DrawString($lignes[0], $grandePolice, [System.Drawing.Brushes]::DarkBlue, 60, 60)
    $y = 220
    foreach ($ligne in $lignes[1..($lignes.Length - 1)]) {
        $g.DrawString($ligne, $petitePolice, [System.Drawing.Brushes]::Black, 60, $y)
        $y += 90
    }

    $image.Save((Join-Path $dossier $fichier), [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $image.Dispose()
    Write-Host "Cree : $fichier"
}

Nouvelle-Boite "doliprane-synthetique.png" @("DOLIPRANE", "Paracetamol 1000 mg", "8 comprimes", "Voie orale", "Sanofi")
Nouvelle-Boite "augmentin-synthetique.png" @("AUGMENTIN", "1 g/125 mg", "amoxicilline / acide clavulanique", "poudre pour suspension buvable en sachets", "GSK")

# Image sans aucun texte : pour tester le cas NON_RECONNU
$vide = New-Object System.Drawing.Bitmap 800, 600
$gv = [System.Drawing.Graphics]::FromImage($vide)
$gv.Clear([System.Drawing.Color]::LightGray)
$vide.Save((Join-Path $dossier "vide.png"), [System.Drawing.Imaging.ImageFormat]::Png)
$gv.Dispose()
$vide.Dispose()
Write-Host "Cree : vide.png"