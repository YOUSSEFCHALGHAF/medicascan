package com.medicascan.dto.scan;

import com.medicascan.entity.Medicament;

/** Médicament tel qu'il est enregistré dans la base de référence. */
public record MedicamentDto(
        Long id,
        String nomCommercial,
        String dci,
        String dosage,
        String forme,
        String laboratoire,
        String classeTherapeutique
) {
    public static MedicamentDto depuis(Medicament m) {
        if (m == null) {
            return null;
        }
        return new MedicamentDto(m.getId(), m.getNomCommercial(), m.getDci(), m.getDosage(),
                m.getForme(), m.getLaboratoire(), m.getClasseTherapeutique());
    }
}