package com.medicascan.dto.medecin;

import com.medicascan.entity.Medecin;

public record MedecinPublicDto(Long id, String nom, String prenom, String specialite, String etablissement) {

    public static MedecinPublicDto depuis(Medecin m) {
        return new MedecinPublicDto(m.getId(), m.getNom(), m.getPrenom(),
                m.getSpecialite(), m.getEtablissement());
    }
}