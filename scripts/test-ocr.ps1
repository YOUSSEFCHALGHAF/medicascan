# test-ocr.ps1 : compare 3 modes de segmentation de Tesseract sur une image
param(
    [string]$Image = "D:\les projets\medicascan\application mobile\medicascan\images-test\doliprane.jpg"
)

if (-not (Test-Path $Image)) {
    Write-Host "Image introuvable : $Image" -ForegroundColor Red
    exit 1
}

# 3 = page automatique, 6 = bloc de texte uniforme, 11 = texte epars
foreach ($psm in 3, 6, 11) {
    Write-Host "===== Mode PSM $psm =====" -ForegroundColor Cyan
    tesseract $Image stdout -l fra+eng --psm $psm 2>$null
    Write-Host ""
}