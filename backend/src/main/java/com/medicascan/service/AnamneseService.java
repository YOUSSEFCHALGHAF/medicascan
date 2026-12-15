package com.medicascan.service;

import com.medicascan.dto.anamnese.*;
import com.medicascan.entity.Anamnese;
import com.medicascan.entity.Medecin;
import com.medicascan.entity.Patient;
import com.medicascan.entity.SyntheseIA;
import com.medicascan.entity.enums.NiveauUrgence;
import com.medicascan.entity.enums.StatutAnamnese;
import com.medicascan.exception.RegleMetierException;
import com.medicascan.exception.RessourceIntrouvableException;
import com.medicascan.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnamneseService {

    static final String MESSAGE_URGENCE =
            "Vos réponses mentionnent des signes qui peuvent nécessiter une prise en charge rapide. "
                    + "Si vos symptômes sont importants ou s'aggravent, appelez immédiatement le SAMU au 190 "
                    + "ou rendez-vous aux urgences les plus proches, sans attendre la réponse de votre médecin.";

    private final AnamneseRepository anamneseRepository;
    private final SyntheseIARepository syntheseRepository;
    private final PatientRepository patientRepository;
    private final MedecinRepository medecinRepository;
    private final ConsultationRepository consultationRepository;
    private final IaService iaService;
    private final AlerteMedicaleService alerteMedicaleService;
    private final TransactionTemplate transactionTemplate;

    // =========================== Côté patient ===========================

    @Transactional
    public AnamneseDto creer(Long patientId, AnamneseRequest requete) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient introuvable"));
        Anamnese anamnese = new Anamnese();
        anamnese.setPatient(patient);
        remplir(anamnese, requete);
        anamneseRepository.save(anamnese);
        return versDtoPatient(anamnese);
    }

    @Transactional
    public AnamneseDto modifier(Long patientId, Long anamneseId, AnamneseRequest requete) {
        Anamnese anamnese = trouverPourPatient(patientId, anamneseId);
        if (anamnese.getStatut() != StatutAnamnese.BROUILLON) {
            throw new RegleMetierException("Une anamnèse soumise ne peut plus être modifiée");
        }
        remplir(anamnese, requete);
        return versDtoPatient(anamnese);
    }

    /** Soumission + analyse par l'IA et les règles. Volontairement SANS @Transactional. */
    public AnamneseDto soumettre(Long patientId, Long anamneseId) {

        // 1. Transaction courte : passer en SOUMISE et copier les données anonymisées
        ContexteClinique contexte = transactionTemplate.execute(statut -> {
            Anamnese a = trouverPourPatient(patientId, anamneseId);
            if (a.getStatut() == StatutAnamnese.BROUILLON) {
                a.soumettre();
            } else if (a.getStatut() != StatutAnamnese.SOUMISE) {
                throw new RegleMetierException("Cette anamnèse a déjà été analysée");
            }
            // Statut SOUMISE : une analyse précédente a échoué, on réessaie
            return ContexteClinique.depuis(a);
        });

        // 2. Hors transaction : LLM local + règles déterministes
        IaService.ReponseIa<ResultatSyntheseIa> reponse = iaService.genererSynthese(contexte.versTexteAnonyme());
        ResultatSyntheseIa resultat = reponse.resultat();

        List<String> signes = alerteMedicaleService.detecterSignesDeGravite(contexte.texteSituationActuelle());
        List<String> conflits = alerteMedicaleService.detecterConflitsAllergiesTraitements(contexte);
        List<String> alertes = Stream.concat(signes.stream(), conflits.stream()).toList();

        // Urgence finale = la plus élevée entre l'IA et les règles
        NiveauUrgence urgenceIa = resultat.niveauUrgence() == null
                ? NiveauUrgence.MOYEN                      // l'IA ne s'est pas prononcée : prudence
                : resultat.niveauUrgence();
        NiveauUrgence urgenceRegles = !signes.isEmpty() ? NiveauUrgence.ELEVE
                : !conflits.isEmpty() ? NiveauUrgence.MOYEN
                  : NiveauUrgence.FAIBLE;
        NiveauUrgence urgenceFinale = AlerteMedicaleService.plusEleve(urgenceIa, urgenceRegles);

        // 3. Transaction courte : enregistrer la synthèse
        AnamneseDto dto = transactionTemplate.execute(statut -> {
            Anamnese a = trouverPourPatient(patientId, anamneseId);
            SyntheseIA synthese = new SyntheseIA();
            synthese.setResume(resultat.resume());
            synthese.setDonneesStructureesJson(reponse.jsonBrut());
            synthese.setNiveauUrgence(urgenceFinale);
            synthese.setAlertes(String.join("\n", alertes));
            synthese.setModeleIa(reponse.modele());
            synthese.setScoreConfiance(resultat.confiance());
            a.setSynthese(synthese);              // relie les deux côtés et passe en ANALYSEE
            anamneseRepository.saveAndFlush(a);   // la cascade enregistre la synthèse
            return versDtoPatient(a);
        });

        log.info("Anamnèse {} analysée : urgence {} (IA {}, règles {}), {} alerte(s), {} ms",
                anamneseId, urgenceFinale, urgenceIa, urgenceRegles, alertes.size(), reponse.dureeMs());
        return dto;
    }

    @Transactional(readOnly = true)
    public List<AnamneseResumeDto> mesAnamneses(Long patientId) {
        return anamneseRepository.findByPatientIdOrderByDateCreationDesc(patientId).stream()
                .map(a -> AnamneseResumeDto.depuis(a, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public AnamneseDto consulterPourPatient(Long patientId, Long anamneseId) {
        return versDtoPatient(trouverPourPatient(patientId, anamneseId));
    }

    // =========================== Côté médecin ===========================

    /** File d'attente : anamnèses analysées de mes patients, les plus urgentes d'abord. */
    @Transactional(readOnly = true)
    public List<AnamneseResumeDto> aValider(Long medecinId) {
        return anamneseRepository.trouverParStatutPourMedecin(medecinId, StatutAnamnese.ANALYSEE).stream()
                .map(a -> AnamneseResumeDto.depuis(a, true))
                .sorted(Comparator.comparingInt((AnamneseResumeDto r) ->
                        r.niveauUrgence() == null ? -1 : r.niveauUrgence().ordinal()).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnamneseResumeDto> anamnesesDuPatient(Long medecinId, Long patientId) {
        verifierSuivi(medecinId, patientId);
        return anamneseRepository.findByPatientIdOrderByDateCreationDesc(patientId).stream()
                .filter(a -> a.getStatut() != StatutAnamnese.BROUILLON)   // les brouillons restent privés
                .map(a -> AnamneseResumeDto.depuis(a, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public AnamneseDto consulterPourMedecin(Long medecinId, Long anamneseId) {
        Anamnese anamnese = anamneseRepository.findById(anamneseId)
                .orElseThrow(() -> new RessourceIntrouvableException("Anamnèse introuvable"));
        verifierSuivi(medecinId, anamnese.getPatient().getId());
        if (anamnese.getStatut() == StatutAnamnese.BROUILLON) {
            throw new AccessDeniedException("Cette anamnèse est encore un brouillon du patient");
        }
        return versDtoMedecin(anamnese);
    }

    /** Le médecin corrige (facultatif) puis valide la synthèse. */
    @Transactional
    public AnamneseDto validerSynthese(Long medecinId, Long syntheseId, ValidationSyntheseRequest requete) {
        SyntheseIA synthese = syntheseRepository.findById(syntheseId)
                .orElseThrow(() -> new RessourceIntrouvableException("Synthèse introuvable"));
        Anamnese anamnese = synthese.getAnamnese();
        verifierSuivi(medecinId, anamnese.getPatient().getId());

        if (synthese.isValidee()) {
            throw new RegleMetierException("Cette synthèse a déjà été validée");
        }
        Medecin medecin = medecinRepository.findById(medecinId)
                .orElseThrow(() -> new RessourceIntrouvableException("Médecin introuvable"));

        if (requete != null && requete.niveauUrgence() != null) {
            synthese.setNiveauUrgence(requete.niveauUrgence());   // le médecin a le dernier mot
        }
        synthese.valider(medecin, requete == null ? null : requete.correction());   // passe l'anamnèse en VALIDEE

        log.info("Synthèse {} validée par le médecin {}", syntheseId, medecinId);
        return versDtoMedecin(anamnese);
    }

    // =========================== Outils ===========================

    private void verifierSuivi(Long medecinId, Long patientId) {
        if (!consultationRepository.existsByPatientIdAndMedecinId(patientId, medecinId)) {
            throw new AccessDeniedException("Ce patient ne vous a pas partagé son dossier");
        }
    }

    private Anamnese trouverPourPatient(Long patientId, Long anamneseId) {
        return anamneseRepository.findByIdAndPatientId(anamneseId, patientId)
                .orElseThrow(() -> new RessourceIntrouvableException("Anamnèse introuvable"));
    }

    private void remplir(Anamnese a, AnamneseRequest r) {
        a.setMotifConsultation(r.motifConsultation().trim());
        a.setSymptomes(r.symptomes());
        a.setAntecedentsPersonnels(r.antecedentsPersonnels());
        a.setAntecedentsFamiliaux(r.antecedentsFamiliaux());
        a.setModeDeVie(r.modeDeVie());
        a.setTexteLibre(r.texteLibre());
    }

    /** Vue patient : synthèse cachée tant qu'elle n'est pas validée, sauf message d'urgence. */
    private AnamneseDto versDtoPatient(Anamnese a) {
        SyntheseIA s = a.getSynthese();
        SyntheseDto synthese = (s != null && s.isValidee()) ? versSyntheseDto(s) : null;
        String messageUrgence = (s != null && s.getNiveauUrgence() == NiveauUrgence.ELEVE)
                ? MESSAGE_URGENCE : null;
        return AnamneseDto.depuis(a, synthese, messageUrgence);
    }

    /** Vue médecin : tout est visible. */
    private AnamneseDto versDtoMedecin(Anamnese a) {
        SyntheseDto synthese = a.getSynthese() == null ? null : versSyntheseDto(a.getSynthese());
        return AnamneseDto.depuis(a, synthese, null);
    }

    private SyntheseDto versSyntheseDto(SyntheseIA s) {
        return SyntheseDto.depuis(s, iaService.lireSynthese(s.getDonneesStructureesJson()));
    }
}