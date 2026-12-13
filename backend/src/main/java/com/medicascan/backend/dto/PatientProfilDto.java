package com.medicascan.backend.dto;


import com.medicascan.backend.entity.Patient;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

/** Dossier d'un patient : vu par le patient lui-même ou par son médecin. */
public record PatientProfilDto(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        LocalDate dateNaissance,
        Integer age,
        String sexe,
        String groupeSanguin,
        Double poids,
        Double taille,
        List<AllergieDto> allergies,
        List<TraitementDto> traitements
) {
    public static PatientProfilDto depuis(Patient p) {
        Integer age = p.getDateNaissance() == null ? null
                : Period.between(p.getDateNaissance(), LocalDate.now()).getYears();

        return new PatientProfilDto(
                p.getId(), p.getNom(), p.getPrenom(), p.getEmail(), p.getTelephone(),
                p.getDateNaissance(), age, p.getSexe(), p.getGroupeSanguin(),
                p.getPoids(), p.getTaille(),
                p.getAllergies().stream().map(AllergieDto::depuis).toList(),
                p.getTraitements().stream().map(TraitementDto::depuis).toList());
    }
}