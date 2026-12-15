package com.medicascan.dto.scan;

import com.medicascan.entity.enums.StatutScan;

import java.time.LocalDateTime;
import java.util.List;

/** Réponse complète renvoyée à l'application après un scan. */
public record ScanResponse(
        Long id,
        StatutScan statut,                  // RECONNU ou NON_RECONNU
        String message,                     // phrase à afficher à l'utilisateur
        Double scoreConfiance,              // score final entre 0 et1
        boolean verifieEnBase,              // le médicament existe-t-il dans MySQL ?
        MedicamentDto medicament,           // fiche de la base (null si non vérifié)
        ResultatIaMedicament lectureIa,     // ce que le LLM a compris
        List<String> alertes,               // ex. allergie
        String texteOcr,                    // texte brut lu (utile pour déboguer)
        LocalDateTime dateScan,
        long dureeOcrMs,
        long dureeIaMs,
        long dureeTotaleMs
) {
}