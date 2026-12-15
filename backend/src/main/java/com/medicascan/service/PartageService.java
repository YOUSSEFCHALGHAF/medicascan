package com.medicascan.service;

import com.medicascan.dto.medecin.MedecinPublicDto;
import com.medicascan.dto.medecin.PartageRequest;
import com.medicascan.entity.Anamnese;
import com.medicascan.entity.Consultation;
import com.medicascan.entity.Medecin;
import com.medicascan.entity.Patient;
import com.medicascan.entity.enums.StatutAnamnese;
import com.medicascan.exception.ConflitException;
import com.medicascan.exception.RegleMetierException;
import com.medicascan.exception.RessourceIntrouvableException;
import com.medicascan.repository.AnamneseRepository;
import com.medicascan.repository.ConsultationRepository;
import com.medicascan.repository.MedecinRepository;
import com.medicascan.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PartageService {

    private final MedecinRepository medecinRepository;
    private final PatientRepository patientRepository;
    private final AnamneseRepository anamneseRepository;
    private final ConsultationRepository consultationRepository;

    /** Annuaire des médecins actifs. */
    @Transactional(readOnly = true)
    public List<MedecinPublicDto> annuaire() {
        return medecinRepository.findByActifTrueOrderByNomAsc().stream()
                .map(MedecinPublicDto::depuis)
                .toList();
    }

    /** Les médecins avec qui j'ai partagé mon dossier. */
    @Transactional(readOnly = true)
    public List<MedecinPublicDto> mesMedecins(Long patientId) {
        return consultationRepository.trouverMedecinsDuPatient(patientId).stream()
                .map(MedecinPublicDto::depuis)
                .toList();
    }

    /** Partager mon dossier (et éventuellement une anamnèse) avec un médecin. */
    @Transactional
    public MedecinPublicDto partager(Long patientId, PartageRequest requete) {
        Medecin medecin = medecinRepository.findById(requete.medecinId())
                .filter(Medecin::isActif)
                .orElseThrow(() -> new RessourceIntrouvableException("Médecin introuvable"));
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient introuvable"));

        Anamnese anamnese = null;
        if (requete.anamneseId() != null) {
            anamnese = anamneseRepository.findByIdAndPatientId(requete.anamneseId(), patientId)
                    .orElseThrow(() -> new RessourceIntrouvableException("Anamnèse introuvable"));
            if (anamnese.getStatut() == StatutAnamnese.BROUILLON) {
                throw new RegleMetierException("Soumettez votre anamnèse avant de la partager");
            }
            if (consultationRepository.existsByPatientIdAndMedecinIdAndAnamneseId(
                    patientId, medecin.getId(), anamnese.getId())) {
                throw new ConflitException("Cette anamnèse est déjà partagée avec ce médecin");
            }
        } else if (consultationRepository.existsByPatientIdAndMedecinId(patientId, medecin.getId())) {
            throw new ConflitException("Votre dossier est déjà partagé avec ce médecin");
        }

        Consultation consultation = new Consultation();
        consultation.setPatient(patient);
        consultation.setMedecin(medecin);
        consultation.setAnamnese(anamnese);
        consultation.setDateConsultation(LocalDateTime.now());
        consultation.setNotesMedecin("Dossier partagé par le patient depuis l'application");
        consultationRepository.save(consultation);

        log.info("Patient {} : dossier partagé avec le médecin {}", patientId, medecin.getId());
        return MedecinPublicDto.depuis(medecin);
    }
}