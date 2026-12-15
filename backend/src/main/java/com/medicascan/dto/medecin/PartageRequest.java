package com.medicascan.dto.medecin;

import jakarta.validation.constraints.NotNull;

public record PartageRequest(
        @NotNull(message = "Choisissez un médecin")
        Long medecinId,
        Long anamneseId          // facultatif : anamnèse à rattacher au partage
) {
}