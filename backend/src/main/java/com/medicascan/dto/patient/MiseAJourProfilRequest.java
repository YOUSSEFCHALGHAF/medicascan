package com.medicascan.dto.patient;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Champs modifiables par le patient. Un champ null n'est pas modifié. */
public record MiseAJourProfilRequest(

        @Size(max = 20, message = "20 caractères maximum")
        String telephone,

        @Positive(message = "Le poids doit être positif")
        @Max(value = 400, message = "Poids irréaliste")
        Double poids,

        @Positive(message = "La taille doit être positive")
        @Max(value = 250, message = "Taille en cm irréaliste")
        Double taille,

        @Pattern(regexp = "^(A|B|AB|O)[+-]$", message = "Groupe sanguin invalide (ex. A+, O-)")
        String groupeSanguin
) {
}