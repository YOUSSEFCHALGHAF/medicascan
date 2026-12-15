package com.medicascan.service;

import com.medicascan.dto.scan.*;
import com.medicascan.entity.Medicament;
import com.medicascan.entity.Patient;
import com.medicascan.entity.ScanMedicament;
import com.medicascan.entity.TraitementEnCours;
import com.medicascan.entity.enums.StatutScan;
import com.medicascan.exception.RegleMetierException;
import com.medicascan.exception.RessourceIntrouvableException;
import com.medicascan.repository.AllergieRepository;
import com.medicascan.repository.PatientRepository;
import com.medicascan.repository.ScanMedicamentRepository;
import com.medicascan.repository.TraitementEnCoursRepository;
import com.medicascan.util.TexteUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScanService {

    private static final int MIN_CARACTERES_LUS = 4;

    private final StockageImageService stockageImageService;
    private final OcrService ocrService;
    private final IaService iaService;
    private final RechercheMedicamentService rechercheMedicamentService;
    private final ScanMedicamentRepository scanRepository;
    private final PatientRepository patientRepository;
    private final AllergieRepository allergieRepository;
    private final TraitementEnCoursRepository traitementRepository;

    /**
     * Pipeline complet d'un scan.
     * Volontairement SANS @Transactional : l'appel au LLM peut durer plusieurs secondes
     * et on ne veut pas bloquer une connexion MySQL pendant ce temps.
     */
    public ScanResponse analyser(Long patientId, MultipartFile image) {
        long debut = System.currentTimeMillis();
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient introuvable"));

        // 1. Enregistrer l'image et créer le scan EN_COURS
        Path chemin = stockageImageService.enregistrer(image);
        ScanMedicament scan = new ScanMedicament();
        scan.setPatient(patient);
        scan.setCheminImage(chemin.toString());
        scan = scanRepository.save(scan);

        long dureeOcr = 0;
        long dureeIa = 0;
        try {
            // 2. OCR : image → texte
            long t0 = System.currentTimeMillis();
            String texte = ocrService.extraireTexte(chemin);
            dureeOcr = System.currentTimeMillis() - t0;
            scan.setTexteOcr(texte);

            if (TexteUtils.compterCaracteresUtiles(texte) < MIN_CARACTERES_LUS) {
                return nonReconnu(scan, null,
                        "Aucun texte lisible. Reprenez la photo : face avant de la boîte, bien éclairée, nette et de face.",
                        dureeOcr, dureeIa, debut);
            }

            // 3. LLM local : texte → JSON structuré
            IaService.ReponseIa<ResultatIaMedicament> reponseIa = iaService.analyserTexteEmballage(texte);
            dureeIa = reponseIa.dureeMs();
            scan.setResultatIaJson(reponseIa.jsonBrut());
            ResultatIaMedicament lecture = reponseIa.resultat();

            if (lecture.nomCommercial() == null) {
                return nonReconnu(scan, lecture,
                        "Le texte a été lu, mais aucun nom de médicament n'a été identifié.",
                        dureeOcr, dureeIa, debut);
            }

            // 4. Base de référence : JSON → médicament MySQL
            Optional<RechercheMedicamentService.Correspondance> correspondance =
                    rechercheMedicamentService.trouver(lecture);
            Medicament medicament = correspondance
                    .map(RechercheMedicamentService.Correspondance::medicament)
                    .orElse(null);

            // Score final : confiance du LLM + ressemblance avec la base (pénalisé si non vérifié)
            double confianceIa = lecture.confiance() == null ? 0.5 : lecture.confiance();
            double score = correspondance
                    .map(c -> (confianceIa + c.similarite()) / 2)
                    .orElse(confianceIa * 0.6);

            scan.setMedicament(medicament);
            scan.setScoreConfiance(arrondir(score));
            scan.setStatut(StatutScan.RECONNU);
            scan = scanRepository.save(scan);

            // 5. Sécurité du patient : allergies
            List<String> alertes = verifierAllergies(patientId, medicament);

            String message = medicament != null
                    ? "Médicament reconnu et vérifié dans la base de référence."
                    : "Médicament lu par l'IA mais absent de la base : informations NON vérifiées.";

            long dureeTotale = System.currentTimeMillis() - debut;
            log.info("Scan {} : {} (score {}) en {} ms [OCR {} ms, IA {} ms]", scan.getId(),
                    lecture.nomCommercial(), scan.getScoreConfiance(), dureeTotale, dureeOcr, dureeIa);

            return new ScanResponse(scan.getId(), scan.getStatut(), message, scan.getScoreConfiance(),
                    medicament != null, MedicamentDto.depuis(medicament), lecture, alertes, texte,
                    scan.getDateScan(), dureeOcr, dureeIa, dureeTotale);

        } catch (RuntimeException e) {
            // OCR ou IA en panne : on garde la trace du scan, puis l'erreur remonte (400 ou 503)
            scan.setStatut(StatutScan.NON_RECONNU);
            scanRepository.save(scan);
            throw e;
        }
    }

    /** Historique des scans du patient connecté. */
    @Transactional(readOnly = true)
    public List<ScanResumeDto> historique(Long patientId) {
        return scanRepository.findByPatientIdOrderByDateScanDesc(patientId).stream()
                .map(ScanResumeDto::depuis)
                .toList();
    }

    /** Le patient valide un scan : le médicament rejoint ses traitements en cours. */
    @Transactional
    public ScanResumeDto confirmer(Long patientId, Long scanId, ConfirmationScanRequest requete) {
        ScanMedicament scan = scanRepository.findById(scanId)
                .filter(s -> s.getPatient().getId().equals(patientId))   // seulement SES scans
                .orElseThrow(() -> new RessourceIntrouvableException("Scan introuvable"));

        if (scan.getMedicament() == null) {
            throw new RegleMetierException(
                    "Ce médicament n'a pas été vérifié dans la base : il ne peut pas être ajouté à vos traitements.");
        }
        scan.confirmer();   // règle de l'entité : seul un scan RECONNU peut être confirmé

        TraitementEnCours traitement = new TraitementEnCours();
        traitement.setPatient(scan.getPatient());
        traitement.setMedicament(scan.getMedicament());
        traitement.setPosologie(requete == null ? null : requete.posologie());
        traitement.setDateDebut(LocalDate.now());
        traitementRepository.save(traitement);

        return ScanResumeDto.depuis(scan);
    }

    // ---------- Méthodes privées ----------

    private ScanResponse nonReconnu(ScanMedicament scan, ResultatIaMedicament lecture, String message,
                                    long dureeOcr, long dureeIa, long debut) {
        scan.setStatut(StatutScan.NON_RECONNU);
        scan.setScoreConfiance(0.0);
        ScanMedicament enregistre = scanRepository.save(scan);
        return new ScanResponse(enregistre.getId(), enregistre.getStatut(), message, 0.0, false, null,
                lecture, List.of(), enregistre.getTexteOcr(), enregistre.getDateScan(),
                dureeOcr, dureeIa, System.currentTimeMillis() - debut);
    }

    /** Compare les allergies déclarées avec le nom, la DCI et la classe du médicament. */
    private List<String> verifierAllergies(Long patientId, Medicament medicament) {
        if (medicament == null) {
            return List.of();
        }
        String composition = TexteUtils.normaliser(
                Objects.toString(medicament.getNomCommercial(), "") + " "
                        + Objects.toString(medicament.getDci(), "") + " "
                        + Objects.toString(medicament.getClasseTherapeutique(), ""));

        return allergieRepository.findByPatientId(patientId).stream()
                .filter(a -> {
                    String substance = TexteUtils.normaliser(a.getSubstance());
                    return !substance.isEmpty() && composition.contains(substance);
                })
                .map(a -> "Attention : vous avez déclaré une allergie à " + a.getSubstance()
                        + " (" + a.getSeverite() + "). Demandez l'avis de votre médecin ou pharmacien"
                        + " avant de prendre ce médicament.")
                .toList();
    }

    private double arrondir(double valeur) {
        return Math.round(valeur * 100) / 100.0;
    }
}