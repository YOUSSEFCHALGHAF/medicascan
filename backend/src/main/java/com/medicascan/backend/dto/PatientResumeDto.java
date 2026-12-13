package com.medicascan.backend.dto;


import com.medicascan.backend.entity.Patient;

import java.time.LocalDate;

public record PatientResumeDto(
        Long id,
        String nom,
        String prenom,
        LocalDate dateNaissance,
        String sexe,
        String groupeSanguin
) {
    public static PatientResumeDto depuis(Patient p) {
        return new PatientResumeDto(p.getId(), p.getNom(), p.getPrenom(),
                p.getDateNaissance(), p.getSexe(), p.getGroupeSanguin());
    }
}