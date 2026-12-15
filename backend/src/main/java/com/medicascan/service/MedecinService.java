package com.medicascan.service;


import com.medicascan.dto.medecin.PatientResumeDto;
import com.medicascan.dto.patient.PatientProfilDto;
import com.medicascan.repository.ConsultationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MedecinService {

    private final ConsultationRepository consultationRepository;
    private final PatientService patientService;

    @Transactional(readOnly = true)
    public List<PatientResumeDto> listerPatients(Long medecinId) {
        return consultationRepository.trouverPatientsDuMedecin(medecinId).stream()
                .map(PatientResumeDto::depuis)
                .toList();
    }

    /** Règle de confidentialité : le médecin doit suivre ce patient. */
    @Transactional(readOnly = true)
    public PatientProfilDto consulterDossier(Long medecinId, Long patientId) {
        if (!consultationRepository.existsByPatientIdAndMedecinId(patientId, medecinId)) {
            throw new AccessDeniedException("Ce patient ne vous a pas partagé son dossier");
        }
        return patientService.getProfil(patientId);
    }
}