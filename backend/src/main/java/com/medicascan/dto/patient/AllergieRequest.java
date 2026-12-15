package com.medicascan.dto.patient;

import com.medicascan.entity.enums.Severite;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AllergieRequest(

        @NotBlank(message = "La substance est obligatoire")
        @Size(max = 100, message = "100 caractères maximum")
        String substance,

        @NotNull(message = "La sévérité est obligatoire : LEGERE, MODEREE ou SEVERE")
        Severite severite
) {
}