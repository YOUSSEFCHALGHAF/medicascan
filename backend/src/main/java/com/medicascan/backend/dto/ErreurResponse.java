package com.medicascan.backend.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Format unique des erreurs renvoyées par l'API.
 * Exemple :
 * { "statut" : 404, "erreur" : "Not Found", "message" : "Patient introuvable",
 *   "chemin" : "/api/patients/me", "horodatage" : "...", "details" : {} }
 */
public record ErreurResponse(
        int statut,
        String erreur,
        String message,
        String chemin,
        LocalDateTime horodatage,
        Map<String, String> details   // erreurs champ par champ (validation)
) {
}