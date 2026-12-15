package com.medicascan.dto.scan;

import jakarta.validation.constraints.Size;

/** Corps facultatif de la confirmation : la posologie que le patient suit. */
public record ConfirmationScanRequest(
        @Size(max = 150, message = "150 caractères maximum")
        String posologie
) {
}