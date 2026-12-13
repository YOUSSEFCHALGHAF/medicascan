package com.medicascan.backend.service;


import com.medicascan.backend.dto.AllergieRequest;
import com.medicascan.backend.dto.MiseAJourProfilRequest;
import com.medicascan.backend.dto.PatientProfilDto;
import com.medicascan.backend.entity.Allergie;
import com.medicascan.backend.entity.Patient;
import com.medicascan.backend.exception.ConflitException;
import com.medicascan.backend.exception.RessourceIntrouvableException;
import com.medicascan.backend.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;

    @Transactional(readOnly = true)
    public PatientProfilDto getProfil(Long patientId) {
        return PatientProfilDto.depuis(trouver(patientId));
    }

    /** Met à jour uniquement les champs envoyés (non null). */
    @Transactional
    public PatientProfilDto mettreAJour(Long patientId, MiseAJourProfilRequest requete) {
        Patient patient = trouver(patientId);
        if (requete.telephone() != null)     patient.setTelephone(requete.telephone().trim());
        if (requete.poids() != null)         patient.setPoids(requete.poids());
        if (requete.taille() != null)        patient.setTaille(requete.taille());
        if (requete.groupeSanguin() != null) patient.setGroupeSanguin(requete.groupeSanguin());
        // Pas de save() : dans une transaction, Hibernate enregistre seul les modifications
        return PatientProfilDto.depuis(patient);
    }

    @Transactional
    public PatientProfilDto ajouterAllergie(Long patientId, AllergieRequest requete) {
        Patient patient = trouver(patientId);
        String substance = requete.substance().trim();

        boolean dejaPresente = patient.getAllergies().stream()
                .anyMatch(a -> a.getSubstance().equalsIgnoreCase(substance));
        if (dejaPresente) {
            throw new ConflitException("Cette allergie est déjà enregistrée");
        }

        patient.ajouterAllergie(new Allergie(substance, requete.severite()));
        patientRepository.saveAndFlush(patient);   // flush : la nouvelle allergie reçoit son id
        return PatientProfilDto.depuis(patient);
    }

    Patient trouver(Long patientId) {
        return patientRepository.findById(patientId)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient introuvable"));
    }
}