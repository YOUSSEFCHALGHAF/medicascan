package com.medicascan.dto.patient;



import com.medicascan.entity.Medicament;
import com.medicascan.entity.TraitementEnCours;

import java.time.LocalDate;

public record TraitementDto(
        Long id,
        Long medicamentId,
        String medicament,
        String dci,
        String dosage,
        String posologie,
        LocalDate dateDebut,
        LocalDate dateFin,
        boolean actif
) {
    public static TraitementDto depuis(TraitementEnCours t) {
        Medicament m = t.getMedicament();
        return new TraitementDto(t.getId(), m.getId(), m.getNomCommercial(), m.getDci(),
                m.getDosage(), t.getPosologie(), t.getDateDebut(), t.getDateFin(), t.estActif());
    }
}