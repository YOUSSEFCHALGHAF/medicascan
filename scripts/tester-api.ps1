# tester-api.ps1 : lance tous les tests de l'API MedicaScan (dossiers 00 a 99), sans Postman ni Thunder
# Usage :  .\tester-api.ps1
#          .\tester-api.ps1 -BaseUrl "http://localhost:8081" -Modele "llama3.2:3b"
param(
    [string]$BaseUrl   = "http://localhost:8081",
    [string]$OllamaUrl = "http://localhost:11434",
    [string]$Modele    = "llama3.2:3b",
    [string]$DossierImages = "",
    [string]$FichierTexte  = ""
)

$ErrorActionPreference = "Continue"
$racine = Split-Path $PSScriptRoot -Parent
if (-not $DossierImages) { $DossierImages = Join-Path $racine "images-test" }
if (-not $FichierTexte)  { $FichierTexte  = Join-Path $racine "README.md" }
$utf8 = New-Object System.Text.UTF8Encoding $false

# ------------------------------------------------------------------ outils
$script:ok = 0; $script:ko = 0; $script:echecs = @(); $script:req = ""; $script:corpsAffiche = $false

function Appel {
    param([string]$Methode, [string]$Url, $Corps = $null, [string]$Jeton = "",
          [hashtable]$Fichiers = $null, [hashtable]$Champs = $null)
    $sortie = [System.IO.Path]::GetTempFileName()
    $a = @("-s", "--max-time", "300", "-X", $Methode, "-o", $sortie, "-w", "%{http_code}")
    if ($Jeton) { $a += @("-H", "Authorization: Bearer $Jeton") }
    if ($null -ne $Corps) {
        $texteCorps = if ($Corps -is [string]) { $Corps } else { $Corps | ConvertTo-Json -Depth 6 }
        $fc = [System.IO.Path]::GetTempFileName()
        [System.IO.File]::WriteAllText($fc, $texteCorps, $utf8)
        $a += @("-H", "Content-Type: application/json", "--data-binary", "@$fc")
    }
    if ($Fichiers) {
        foreach ($cle in $Fichiers.Keys) {
            $chemin = $Fichiers[$cle]
            $type = switch -Regex ($chemin) { "\.png$" { "image/png" } "\.jpe?g$" { "image/jpeg" } default { "text/plain" } }
            $a += @("-F", "$cle=@$chemin;type=$type")
        }
    }
    if ($Champs) { foreach ($cle in $Champs.Keys) { $a += @("-F", "$cle=$($Champs[$cle])") } }
    $a += $Url
    $chrono = [System.Diagnostics.Stopwatch]::StartNew()
    $code = & curl.exe @a
    $chrono.Stop()
    $texte = ""
    if (Test-Path $sortie) { $texte = [System.IO.File]::ReadAllText($sortie, [System.Text.Encoding]::UTF8) }
    $json = $null
    if ($texte) { try { $json = $texte | ConvertFrom-Json } catch { } }
    $codeInt = 0; [void][int]::TryParse("$code", [ref]$codeInt)
    Write-Host ("  -> HTTP {0} en {1} ms" -f $codeInt, $chrono.ElapsedMilliseconds) -ForegroundColor DarkGray
    $script:corpsAffiche = $false
    return [PSCustomObject]@{ Code = $codeInt; Texte = $texte; Json = $json; Ms = $chrono.ElapsedMilliseconds }
}

function Requete([string]$titre) {
    $script:req = $titre
    Write-Host ""
    Write-Host $titre -ForegroundColor Cyan
}

function Verifier([string]$nom, [scriptblock]$condition) {
    $resultat = $false
    try { $resultat = [bool](& $condition) } catch { $resultat = $false }
    if ($resultat) {
        $script:ok++
        Write-Host "  [OK] $nom" -ForegroundColor Green
    } else {
        $script:ko++
        $script:echecs += "$($script:req)  >  $nom"
        Write-Host "  [KO] $nom" -ForegroundColor Red
        if (-not $script:corpsAffiche -and $r -and $r.Texte) {
            $extrait = $r.Texte; if ($extrait.Length -gt 400) { $extrait = $extrait.Substring(0, 400) + "..." }
            Write-Host "       Reponse : $extrait" -ForegroundColor DarkYellow
            $script:corpsAffiche = $true
        }
    }
}

function A-Propriete($objet, [string]$nom) { return ($null -ne $objet) -and (@($objet.PSObject.Properties.Name) -contains $nom) }

function Connexion([string]$email, [string]$mdp) {
    return Appel POST "$BaseUrl/api/auth/login" @{ email = $email; motDePasse = $mdp }
}

# ------------------------------------------------------------------ 00 - IA locale
Write-Host "===== 00 - IA locale (Ollama) =====" -ForegroundColor Magenta
Requete "Lister les modeles"
$r = Appel GET "$OllamaUrl/api/tags"
Verifier "Ollama repond (code 200)" { $r.Code -eq 200 }
Verifier "Le modele $Modele est installe" { @($r.Json.models | ForEach-Object { $_.name }) -contains $Modele }

Requete "Extraire medicament (JSON)"
$r = Appel POST "$OllamaUrl/api/generate" @{
    model = $Modele; format = "json"; stream = $false; options = @{ temperature = 0 }
    prompt = "Tu es un assistant pharmaceutique. Reponds UNIQUEMENT en JSON avec les cles nomCommercial, dci, dosage, forme, laboratoire, confiance. Si une information est absente, mets null. Texte OCR : AUGMENTIN 1g/125mg amoxicilline acide clavulanique poudre pour suspension buvable en sachets GSK"
}
$med = $null; try { $med = $r.Json.response | ConvertFrom-Json } catch { }
Verifier "La reponse contient les cles attendues" { (A-Propriete $med "nomCommercial") -and (A-Propriete $med "dci") -and (A-Propriete $med "dosage") }
Verifier "Reponse en moins de 60 secondes" { $r.Ms -lt 60000 }

# ------------------------------------------------------------------ 01 - Authentification
Write-Host ""; Write-Host "===== 01 - Authentification =====" -ForegroundColor Magenta
$emailTest = "test" + [DateTimeOffset]::Now.ToUnixTimeMilliseconds() + "@medicascan.tn"
$inscription = @{ nom = "Test"; prenom = "Patient"; email = $emailTest; motDePasse = "Test1234!";
                  telephone = "+216 20 000 000"; dateNaissance = "1995-03-21"; sexe = "M"; groupeSanguin = "O+" }

Requete "1.1 Inscription d'un nouveau patient"
$r = Appel POST "$BaseUrl/api/auth/register" $inscription
Verifier "201 Created" { $r.Code -eq 201 }
Verifier "Un jeton est renvoye" { $r.Json.token -and $r.Json.type -eq "Bearer" }
Verifier "Role PATIENT et aucun mot de passe dans la reponse" { $r.Json.utilisateur.role -eq "PATIENT" -and -not (A-Propriete $r.Json.utilisateur "motDePasse") }
$nouveauPatientId = $r.Json.utilisateur.id

Requete "1.2 Inscription avec un e-mail déjà utilisé"
$copie = $inscription.Clone(); $copie.email = "patient@medicascan.tn"
$r = Appel POST "$BaseUrl/api/auth/register" $copie
Verifier "409 Conflict" { $r.Code -eq 409 }
Verifier "Message explicite" { $r.Json.message -like "*existe déjà*" }

Requete "1.3 Inscription avec des données invalides"
$r = Appel POST "$BaseUrl/api/auth/register" @{ nom = ""; prenom = "X"; email = "pas-un-email"; motDePasse = "court"; groupeSanguin = "Z+" }
Verifier "400 Bad Request" { $r.Code -eq 400 }
Verifier "Une erreur par champ invalide" { ((@($r.Json.details.PSObject.Properties.Name) | Sort-Object) -join ",") -eq "email,groupeSanguin,motDePasse,nom" }

Requete "1.4 Connexion avec un mauvais mot de passe"
$r = Connexion "patient@medicascan.tn" "Faux12345"
Verifier "401 Unauthorized" { $r.Code -eq 401 }

Requete "1.5 Connexion patient"
$r = Connexion "patient@medicascan.tn" "Patient123!"
Verifier "200 OK" { $r.Code -eq 200 }
$token = $r.Json.token; $patientAmiraId = $r.Json.utilisateur.id
Verifier "Jeton recupere" { [bool]$token }

Requete "1.6 Qui suis-je ?"
$r = Appel GET "$BaseUrl/api/auth/me" -Jeton $token
Verifier "200 OK et bon utilisateur" { $r.Code -eq 200 -and $r.Json.email -eq "patient@medicascan.tn" }

Requete "1.7 Sans jeton"
$r = Appel GET "$BaseUrl/api/patients/me"
Verifier "401 sans jeton" { $r.Code -eq 401 }
Verifier "Erreur au format JSON commun" { ((@($r.Json.PSObject.Properties.Name) | Sort-Object) -join ",") -eq "chemin,details,erreur,horodatage,message,statut" }

Requete "1.8 Jeton falsifié"
$r = Appel GET "$BaseUrl/api/patients/me" -Jeton ($token + "abc")
Verifier "401 avec une signature invalide" { $r.Code -eq 401 }

# ------------------------------------------------------------------ 02 - Patient
Write-Host ""; Write-Host "===== 02 - Patient =====" -ForegroundColor Magenta
Requete "2.1 Mon dossier"
$r = Appel GET "$BaseUrl/api/patients/me" -Jeton $token
Verifier "200 OK" { $r.Code -eq 200 }
Verifier "Allergie à la pénicilline présente" { @($r.Json.allergies | ForEach-Object { $_.substance }) -contains "Pénicilline" }
Verifier "Au moins un traitement en cours" { @($r.Json.traitements).Count -ge 1 }
Verifier "Âge calculé automatiquement" { $r.Json.age -is [ValueType] }

Requete "2.2 Modifier mon profil"
$r = Appel PUT "$BaseUrl/api/patients/me" @{ poids = 63.5; telephone = "+216 22 111 222" } -Jeton $token
Verifier "Profil mis à jour" { $r.Code -eq 200 -and $r.Json.poids -eq 63.5 }

Requete "2.3 Ajouter une allergie"
$r = Appel POST "$BaseUrl/api/patients/me/allergies" @{ substance = "Arachide"; severite = "MODEREE" } -Jeton $token
Verifier "201 ou 409" { @(201, 409) -contains $r.Code }

Requete "2.4 Un patient tente une route admin"
$r = Appel GET "$BaseUrl/api/admin/utilisateurs" -Jeton $token
Verifier "403 Forbidden" { $r.Code -eq 403 }

Requete "2.5 Un patient tente une route médecin"
$r = Appel GET "$BaseUrl/api/medecin/patients" -Jeton $token
Verifier "403 Forbidden" { $r.Code -eq 403 }

# ------------------------------------------------------------------ 06 - Scans
Write-Host ""; Write-Host "===== 06 - Scans =====" -ForegroundColor Magenta
Requete "6.1 Connexion patient"
$r = Connexion "patient@medicascan.tn" "Patient123!"
Verifier "200 OK" { $r.Code -eq 200 }
$token = $r.Json.token

Requete "6.2 Scanner Doliprane"
$r = Appel POST "$BaseUrl/api/scans" -Jeton $token -Fichiers @{ image = (Join-Path $DossierImages "doliprane-synthetique.png") }
Verifier "201 Created" { $r.Code -eq 201 }
Verifier "Doliprane reconnu et vérifié dans la base" { $r.Json.statut -eq "RECONNU" -and $r.Json.verifieEnBase -eq $true -and $r.Json.medicament.nomCommercial -eq "Doliprane" }
Verifier "Aucune alerte (pas d'allergie au paracétamol)" { @($r.Json.alertes).Count -eq 0 }
if ($r.Json) { Write-Host ("       Durées : OCR {0} ms, IA {1} ms, total {2} ms" -f $r.Json.dureeOcrMs, $r.Json.dureeIaMs, $r.Json.dureeTotaleMs) -ForegroundColor DarkGray }
$scanIdDoliprane = $r.Json.id

Requete "6.3 Scanner Augmentin (alerte allergie)"
$r = Appel POST "$BaseUrl/api/scans" -Jeton $token -Fichiers @{ image = (Join-Path $DossierImages "augmentin-synthetique.png") }
Verifier "201 Created" { $r.Code -eq 201 }
Verifier "Augmentin reconnu" { $r.Json.statut -eq "RECONNU" -and $r.Json.medicament.nomCommercial -eq "Augmentin" }
Verifier "Alerte : Amira est allergique à la pénicilline" { @($r.Json.alertes).Count -ge 1 }

Requete "6.4 Image sans texte"
$r = Appel POST "$BaseUrl/api/scans" -Jeton $token -Fichiers @{ image = (Join-Path $DossierImages "vide.png") }
Verifier "201 avec statut NON_RECONNU" { $r.Code -eq 201 -and $r.Json.statut -eq "NON_RECONNU" -and $r.Json.message -like "*Reprenez la photo*" }
$scanIdVide = $r.Json.id

Requete "6.5 Mauvais format de fichier"
$r = Appel POST "$BaseUrl/api/scans" -Jeton $token -Fichiers @{ image = $FichierTexte }
Verifier "400 : format refusé" { $r.Code -eq 400 }

Requete "6.6 Fichier manquant"
$r = Appel POST "$BaseUrl/api/scans" -Jeton $token -Champs @{ autre = "rien" }
Verifier "400 : champ image manquant" { $r.Code -eq 400 -and $r.Json.message -like "*image*" }

Requete "6.7 Historique"
$r = Appel GET "$BaseUrl/api/scans" -Jeton $token
$scans = @($r.Json)
Verifier "Historique trié du plus récent au plus ancien" { $r.Code -eq 200 -and $scans.Count -ge 3 -and ([datetime]$scans[0].dateScan -ge [datetime]$scans[1].dateScan) }

Requete "6.8 Confirmer le scan Doliprane"
$r = Appel PUT "$BaseUrl/api/scans/$scanIdDoliprane/confirmation" @{ posologie = "1 comprimé si douleur, 3 par jour maximum" } -Jeton $token
Verifier "Scan confirmé" { $r.Code -eq 200 -and $r.Json.statut -eq "CONFIRME" }

Requete "6.9 Confirmer une deuxième fois"
$r = Appel PUT "$BaseUrl/api/scans/$scanIdDoliprane/confirmation" @{ posologie = "1 comprimé si douleur, 3 par jour maximum" } -Jeton $token
Verifier "400 : déjà confirmé" { $r.Code -eq 400 }

Requete "6.10 Confirmer le scan sans texte"
$r = Appel PUT "$BaseUrl/api/scans/$scanIdVide/confirmation" -Jeton $token
Verifier "400 : médicament non vérifié" { $r.Code -eq 400 }

Requete "6.11 Le traitement apparaît dans le dossier"
$r = Appel GET "$BaseUrl/api/patients/me" -Jeton $token
Verifier "Doliprane dans les traitements en cours" { @($r.Json.traitements | ForEach-Object { $_.medicament }) -contains "Doliprane" }

# ------------------------------------------------------------------ 07 - Anamnese (patient)
Write-Host ""; Write-Host "===== 07 - Anamnese (patient) =====" -ForegroundColor Magenta
$anamnese = @{ motifConsultation = "Toux et fièvre depuis 3 jours"
               symptomes = "Toux sèche, fièvre à 38,5 °C le soir, fatigue, mal de gorge"
               antecedentsPersonnels = "Asthme léger dans l'enfance"; antecedentsFamiliaux = "Père diabétique"
               modeDeVie = "Non-fumeuse, sport deux fois par semaine"; texteLibre = "" }
$anamneseModifiee = $anamnese.Clone(); $anamneseModifiee.texteLibre = "J'ai pris du Doliprane, ça soulage un peu la fièvre."

Requete "7.1 Connexion patient"
$r = Connexion "patient@medicascan.tn" "Patient123!"
Verifier "200 OK" { $r.Code -eq 200 }
$token = $r.Json.token

Requete "7.2 Annuaire des médecins"
$r = Appel GET "$BaseUrl/api/annuaire/medecins" -Jeton $token
Verifier "Au moins un médecin" { $r.Code -eq 200 -and @($r.Json).Count -ge 1 }
$medecinId = (@($r.Json) | Where-Object { $_.nom -eq "Trabelsi" } | Select-Object -First 1).id
Verifier "Le Dr Trabelsi est dans l'annuaire" { $null -ne $medecinId }

Requete "7.3 Créer un brouillon"
$r = Appel POST "$BaseUrl/api/anamneses" $anamnese -Jeton $token
Verifier "201 et statut BROUILLON" { $r.Code -eq 201 -and $r.Json.statut -eq "BROUILLON" }
$anamneseId = $r.Json.id

Requete "7.4 Modifier le brouillon"
$r = Appel PUT "$BaseUrl/api/anamneses/$anamneseId" $anamneseModifiee -Jeton $token
Verifier "Brouillon modifié" { $r.Code -eq 200 -and $r.Json.texteLibre -like "*Doliprane*" }

Requete "7.5 Brouillon invalide"
$r = Appel POST "$BaseUrl/api/anamneses" @{ motifConsultation = "" } -Jeton $token
Verifier "400 : motif obligatoire" { $r.Code -eq 400 -and (A-Propriete $r.Json.details "motifConsultation") }

Requete "7.6 Partager un brouillon"
$r = Appel POST "$BaseUrl/api/patients/me/partages" @{ medecinId = $medecinId; anamneseId = $anamneseId } -Jeton $token
Verifier "400 : il faut d'abord soumettre" { $r.Code -eq 400 }

Requete "7.7 Soumettre (analyse IA) - peut prendre 20 à 90 s"
$r = Appel POST "$BaseUrl/api/anamneses/$anamneseId/soumission" -Jeton $token
Verifier "200 et statut ANALYSEE" { $r.Code -eq 200 -and $r.Json.statut -eq "ANALYSEE" }
Verifier "Le patient ne voit pas encore la synthèse (non validée)" { $r.Code -eq 200 -and $null -eq $r.Json.synthese }
Verifier "Pas de message d'urgence pour une toux" { $r.Code -eq 200 -and $null -eq $r.Json.messageUrgence }

Requete "7.8 Modifier après soumission"
$r = Appel PUT "$BaseUrl/api/anamneses/$anamneseId" $anamneseModifiee -Jeton $token
Verifier "400 : une anamnèse soumise est figée" { $r.Code -eq 400 }

Requete "7.9 Soumettre une deuxième fois"
$r = Appel POST "$BaseUrl/api/anamneses/$anamneseId/soumission" -Jeton $token
Verifier "400 : déjà analysée" { $r.Code -eq 400 }

Requete "7.10 Partager l'anamnèse avec le médecin"
$r = Appel POST "$BaseUrl/api/patients/me/partages" @{ medecinId = $medecinId; anamneseId = $anamneseId } -Jeton $token
Verifier "201 et bon médecin" { $r.Code -eq 201 -and $r.Json.nom -eq "Trabelsi" }

Requete "7.11 Partager une deuxième fois"
$r = Appel POST "$BaseUrl/api/patients/me/partages" @{ medecinId = $medecinId; anamneseId = $anamneseId } -Jeton $token
Verifier "409 : déjà partagée" { $r.Code -eq 409 }

Requete "7.12 Créer une anamnèse urgente"
$r = Appel POST "$BaseUrl/api/anamneses" @{ motifConsultation = "Douleur à la poitrine"
    symptomes = "Douleur à la poitrine qui serre depuis une heure, qui descend dans le bras gauche, avec des sueurs"
    antecedentsPersonnels = "Hypertension artérielle"; antecedentsFamiliaux = "Père : infarctus à 55 ans"
    modeDeVie = "Fumeuse, un paquet par jour"; texteLibre = "" } -Jeton $token
Verifier "201" { $r.Code -eq 201 }
$anamneseUrgenteId = $r.Json.id

Requete "7.13 Soumettre l'anamnèse urgente - peut prendre 20 à 90 s"
$r = Appel POST "$BaseUrl/api/anamneses/$anamneseUrgenteId/soumission" -Jeton $token
Verifier "Message d'urgence immédiat avec le numéro du SAMU" { $r.Code -eq 200 -and $r.Json.messageUrgence -like "*190*" }

Requete "7.14 Partager l'anamnèse urgente"
$r = Appel POST "$BaseUrl/api/patients/me/partages" @{ medecinId = $medecinId; anamneseId = $anamneseUrgenteId } -Jeton $token
Verifier "201" { $r.Code -eq 201 }

Requete "7.15 Mes médecins"
$r = Appel GET "$BaseUrl/api/patients/me/medecins" -Jeton $token
Verifier "Le Dr Trabelsi a accès à mon dossier" { @($r.Json | ForEach-Object { $_.nom }) -contains "Trabelsi" }

Requete "7.16 Mes anamnèses"
$r = Appel GET "$BaseUrl/api/anamneses" -Jeton $token
Verifier "Au moins 2 anamnèses" { @($r.Json).Count -ge 2 }

# ------------------------------------------------------------------ 08 - Anamnese (medecin)
Write-Host ""; Write-Host "===== 08 - Anamnese (medecin) =====" -ForegroundColor Magenta
Requete "8.1 Connexion médecin"
$r = Connexion "medecin@medicascan.tn" "Medecin123!"
Verifier "200 OK" { $r.Code -eq 200 }
$token = $r.Json.token

Requete "8.2 File d'attente"
$r = Appel GET "$BaseUrl/api/medecin/anamneses/a-valider" -Jeton $token
$file = @($r.Json)
Verifier "Les anamnèses urgentes passent en premier" { $r.Code -eq 200 -and $file[0].niveauUrgence -eq "ELEVE" }
$normale = $file | Where-Object { $_.id -eq $anamneseId } | Select-Object -First 1
Verifier "L'anamnèse soumise en 7.7 est dans la file" { $null -ne $normale }
$syntheseId = $normale.syntheseId

Requete "8.3 Détail avec synthèse IA"
$r = Appel GET "$BaseUrl/api/medecin/anamneses/$anamneseId" -Jeton $token
$s = $r.Json.synthese
Verifier "Synthèse structurée présente" { $s.resume -is [string] -and $s.resume.Length -gt 0 -and $s.symptomes -is [array] -and $s.questionsASuggerer -is [array] -and $s.validee -eq $false }
if (-not $syntheseId) { $syntheseId = $s.id }
if ($s) { Write-Host "       Résumé IA : $($s.resume)" -ForegroundColor DarkGray }

Requete "8.4 Détail de l'anamnèse urgente"
$r = Appel GET "$BaseUrl/api/medecin/anamneses/$anamneseUrgenteId" -Jeton $token
$s = $r.Json.synthese
Verifier "Urgence ELEVE et alerte des règles" { $s.niveauUrgence -eq "ELEVE" -and ((@($s.alertes) -join " ") -like "*Douleur thoracique*") }

Requete "8.5 Historique d'un patient suivi"
$r = Appel GET "$BaseUrl/api/medecin/patients/$patientAmiraId/anamneses" -Jeton $token
Verifier "Aucun brouillon visible par le médecin" { $r.Code -eq 200 -and -not (@($r.Json | ForEach-Object { $_.statut }) -contains "BROUILLON") }

$validation = @{ correction = "Tableau compatible avec une infection virale des voies aériennes. À examiner : auscultation (antécédent d'asthme). Allergie à la pénicilline à retenir en cas d'antibiothérapie."
                 niveauUrgence = "FAIBLE" }
Requete "8.6 Corriger et valider"
$r = Appel PUT "$BaseUrl/api/syntheses/$syntheseId/validation" $validation -Jeton $token
Verifier "Synthèse validée par le médecin" { $r.Code -eq 200 -and $r.Json.statut -eq "VALIDEE" -and $r.Json.synthese.validee -eq $true -and $r.Json.synthese.medecinValidateur -eq "Dr Karim Trabelsi" -and $r.Json.synthese.niveauUrgence -eq "FAIBLE" }

Requete "8.7 Valider une deuxième fois"
$r = Appel PUT "$BaseUrl/api/syntheses/$syntheseId/validation" $validation -Jeton $token
Verifier "400 : déjà validée" { $r.Code -eq 400 }

Requete "8.8 Patient non suivi"
$r = Appel GET "$BaseUrl/api/medecin/patients/$nouveauPatientId/anamneses" -Jeton $token
Verifier "403 : pas de partage, pas d'accès" { $r.Code -eq 403 }

Requete "8.9 Reconnexion patient"
$r = Connexion "patient@medicascan.tn" "Patient123!"
Verifier "200 OK" { $r.Code -eq 200 }
$token = $r.Json.token

Requete "8.10 Le patient voit la synthèse validée"
$r = Appel GET "$BaseUrl/api/anamneses/$anamneseId" -Jeton $token
$s = $r.Json.synthese
Verifier "Synthèse visible après validation, avec la correction du médecin" { $null -ne $s -and $s.validee -eq $true -and $s.correctionMedecin -like "*asthme*" }

Requete "8.11 Synthèse non validée toujours cachée"
$r = Appel GET "$BaseUrl/api/anamneses/$anamneseUrgenteId" -Jeton $token
Verifier "Synthèse cachée mais message d'urgence toujours affiché" { $r.Code -eq 200 -and $null -eq $r.Json.synthese -and $r.Json.messageUrgence -like "*190*" }

# ------------------------------------------------------------------ 04 - Medecin
Write-Host ""; Write-Host "===== 04 - Medecin =====" -ForegroundColor Magenta
Requete "4.1 Connexion médecin"
$r = Connexion "medecin@medicascan.tn" "Medecin123!"
Verifier "200 OK" { $r.Code -eq 200 }
$token = $r.Json.token

Requete "4.2 Mes patients"
$r = Appel GET "$BaseUrl/api/medecin/patients" -Jeton $token
Verifier "Amira fait partie de mes patients" { $r.Code -eq 200 -and (@($r.Json | ForEach-Object { $_.id }) -contains $patientAmiraId) }

Requete "4.3 Dossier d'un patient suivi"
$r = Appel GET "$BaseUrl/api/medecin/patients/$patientAmiraId/dossier" -Jeton $token
Verifier "200 et allergies visibles par le médecin" { $r.Code -eq 200 -and @($r.Json.allergies).Count -ge 1 }

Requete "4.4 Dossier d'un patient NON suivi"
$r = Appel GET "$BaseUrl/api/medecin/patients/$nouveauPatientId/dossier" -Jeton $token
Verifier "403 : le médecin ne suit pas ce patient" { $r.Code -eq 403 }

Requete "4.5 Identifiant invalide"
$r = Appel GET "$BaseUrl/api/medecin/patients/abc/dossier" -Jeton $token
Verifier "400 : paramètre du mauvais type" { $r.Code -eq 400 }

# ------------------------------------------------------------------ 05 - Admin
Write-Host ""; Write-Host "===== 05 - Admin =====" -ForegroundColor Magenta
Requete "5.1 Connexion admin"
$r = Connexion "admin@medicascan.tn" "Admin123!"
Verifier "200 OK" { $r.Code -eq 200 }
$token = $r.Json.token; $adminId = $r.Json.utilisateur.id

Requete "5.2 Liste des utilisateurs"
$r = Appel GET "$BaseUrl/api/admin/utilisateurs" -Jeton $token
Verifier "200 et aucun mot de passe exposé" { $r.Code -eq 200 -and @($r.Json).Count -ge 4 -and -not ($r.Texte -like "*motDePasse*") }

Requete "5.3 Créer un médecin"
$suffixe = [DateTimeOffset]::Now.ToUnixTimeMilliseconds()
$r = Appel POST "$BaseUrl/api/admin/medecins" @{ nom = "Gharbi"; prenom = "Sonia"; email = "medecin$suffixe@medicascan.tn"
    motDePasse = "Medecin123!"; specialite = "Cardiologie"; numeroOrdre = "TN-$suffixe"; etablissement = "Hôpital de démonstration" } -Jeton $token
Verifier "201 et rôle MEDECIN" { $r.Code -eq 201 -and $r.Json.role -eq "MEDECIN" }

Requete "5.4 Désactiver le patient créé en 1.1"
$r = Appel PUT "$BaseUrl/api/admin/utilisateurs/$nouveauPatientId/activation" @{ actif = $false } -Jeton $token
Verifier "Compte désactivé" { $r.Code -eq 200 -and $r.Json.actif -eq $false }

Requete "5.5 L'admin tente de se désactiver lui-même"
$r = Appel PUT "$BaseUrl/api/admin/utilisateurs/$adminId/activation" @{ actif = $false } -Jeton $token
Verifier "400 : règle métier" { $r.Code -eq 400 }

Requete "5.6 Le patient désactivé tente de se connecter"
$r = Connexion $emailTest "Test1234!"
Verifier "403 : compte désactivé" { $r.Code -eq 403 -and $r.Json.message -like "*désactivé*" }

# ------------------------------------------------------------------ 99 - Tests etape 3 (jeton admin)
Write-Host ""; Write-Host "===== 99 - Tests etape 3 =====" -ForegroundColor Magenta
Requete "/api/test/stats"
$r = Appel GET "$BaseUrl/api/test/stats" -Jeton $token
Verifier "Le backend répond (200)" { $r.Code -eq 200 }
Verifier "6 médicaments de test" { $r.Json.medicaments -eq 6 }
Verifier "Au moins 3 utilisateurs" { $r.Json.utilisateurs -ge 3 }

Requete "/api/test/medicaments?q=paracetamol"
$r = Appel GET "$BaseUrl/api/test/medicaments?q=paracetamol" -Jeton $token
Verifier "Doliprane et Dafalgan trouvés" { @($r.Json).Count -eq 2 -and ((@($r.Json) -join " ") -like "*Doliprane*") }

# ------------------------------------------------------------------ bilan
$total = $script:ok + $script:ko
Write-Host ""
Write-Host "==================================================" -ForegroundColor White
$couleur = if ($script:ko -eq 0) { "Green" } else { "Yellow" }
Write-Host ("BILAN : {0} / {1} tests réussis, {2} en échec" -f $script:ok, $total, $script:ko) -ForegroundColor $couleur
if ($script:ko -gt 0) {
    Write-Host "Tests en échec :" -ForegroundColor Red
    $script:echecs | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
}
Write-Host "==================================================" -ForegroundColor White
