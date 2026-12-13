package com.medicascan.backend.dto;

import jakarta.validation.constraints.NotNull;

public record ActivationRequest(
        @NotNull(message = "Indiquez true pour activer ou false pour désactiver")
        Boolean actif
) {
}