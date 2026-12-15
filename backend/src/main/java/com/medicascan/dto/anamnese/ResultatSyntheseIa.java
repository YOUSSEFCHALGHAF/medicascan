package com.medicascan.dto.anamnese;

import com.medicascan.entity.enums.NiveauUrgence;

import java.util.List;
import java.util.Objects;

public record ResultatSyntheseIa(
        String resume,                     // 3 à 5 phrases pour le médecin
        String motifPrincipal,
        List<String> symptomes,
        List<String> antecedents,
        List<String> facteursDeRisque,
        List<String> pointsDeVigilance,
        List<String> questionsASuggerer,   // pour compléter l'anamnèse en consultation
        NiveauUrgence niveauUrgence,
        Double confiance
) {
    /** Remplace les valeurs absentes par des listes vides et borne la confiance. */
    public ResultatSyntheseIa nettoyer() {
        return new ResultatSyntheseIa(
                resume == null ? "" : resume.trim(),
                motifPrincipal == null ? "" : motifPrincipal.trim(),
                liste(symptomes), liste(antecedents), liste(facteursDeRisque),
                liste(pointsDeVigilance), liste(questionsASuggerer),
                niveauUrgence,
                confiance == null ? null : Math.max(0.0, Math.min(1.0, confiance)));
    }

    private static List<String> liste(List<String> valeurs) {
        if (valeurs == null) {
            return List.of();
        }
        return valeurs.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .toList();
    }
}