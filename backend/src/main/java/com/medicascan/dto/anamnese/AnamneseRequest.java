package com.medicascan.dto.anamnese;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnamneseRequest(

        @NotBlank(message = "Le motif de consultation est obligatoire")
        @Size(max = 255, message = "255 caractères maximum")
        String motifConsultation,

        @Size(max = 4000, message = "4000 caractères maximum")
        String symptomes,

        @Size(max = 4000, message = "4000 caractères maximum")
        String antecedentsPersonnels,

        @Size(max = 4000, message = "4000 caractères maximum")
        String antecedentsFamiliaux,

        @Size(max = 4000, message = "4000 caractères maximum")
        String modeDeVie,

        @Size(max = 4000, message = "4000 caractères maximum")
        String texteLibre
) {
}