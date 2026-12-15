package com.medicascan.dto.anamnese;

import com.medicascan.entity.enums.NiveauUrgence;
import jakarta.validation.constraints.Size;

/** Les deux champs sont facultatifs : le médecin peut valider sans rien changer. */
public record ValidationSyntheseRequest(
        @Size(max = 4000, message = "4000 caractères maximum")
        String correction,
        NiveauUrgence niveauUrgence     // permet au médecin de corriger l'urgence estimée
) {
}