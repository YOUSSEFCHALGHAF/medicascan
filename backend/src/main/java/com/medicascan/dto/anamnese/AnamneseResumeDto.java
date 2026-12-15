package com.medicascan.dto.anamnese;

import com.medicascan.entity.Anamnese;
import com.medicascan.entity.SyntheseIA;
import com.medicascan.entity.enums.NiveauUrgence;
import com.medicascan.entity.enums.StatutAnamnese;

import java.time.LocalDateTime;

public record AnamneseResumeDto(
        Long id,
        LocalDateTime dateCreation,
        StatutAnamnese statut,
        String motifConsultation,
        String patient,
        NiveauUrgence niveauUrgence,
        Long syntheseId
) {
    /**
     * vueMedecin = true : urgence et id de synthèse toujours visible.
     * vueMedecin = false (patient) : visibles seulement après validation par le médecin.
     */
    public static AnamneseResumeDto depuis(Anamnese a, boolean vueMedecin) {
        SyntheseIA s = a.getSynthese();
        boolean visible = s != null && (vueMedecin || s.isValidee());
        return new AnamneseResumeDto(a.getId(), a.getDateCreation(), a.getStatut(),
                a.getMotifConsultation(),
                a.getPatient().getPrenom() + " " + a.getPatient().getNom(),
                visible ? s.getNiveauUrgence() : null,
                visible ? s.getId() : null);
    }
}