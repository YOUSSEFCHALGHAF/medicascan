package com.medicascan.dto.anamnese;

import com.medicascan.entity.SyntheseIA;
import com.medicascan.entity.enums.NiveauUrgence;

import java.time.LocalDateTime;
import java.util.List;

public record SyntheseDto(
        Long id,
        String resume,
        String motifPrincipal,
        List<String> symptomes,
        List<String> antecedents,
        List<String> facteursDeRisque,
        List<String> pointsDeVigilance,
        List<String> questionsASuggerer,
        NiveauUrgence niveauUrgence,       // niveau final (éventuellement corrigé par le médecin)
        List<String> alertes,              // alertes des règles déterministes
        Double scoreConfiance,
        String modeleIa,
        LocalDateTime dateGeneration,
        boolean validee,
        String correctionMedecin,
        String medecinValidateur,
        LocalDateTime dateValidation
) {
    public static SyntheseDto depuis(SyntheseIA s, ResultatSyntheseIa d) {
        List<String> alertes = (s.getAlertes() == null || s.getAlertes().isBlank())
                ? List.of() : List.of(s.getAlertes().split("\n"));
        String validateur = s.getMedecinValidateur() == null ? null
                : "Dr " + s.getMedecinValidateur().getPrenom() + " " + s.getMedecinValidateur().getNom();

        return new SyntheseDto(s.getId(), s.getResume(), d.motifPrincipal(), d.symptomes(),
                d.antecedents(), d.facteursDeRisque(), d.pointsDeVigilance(), d.questionsASuggerer(),
                s.getNiveauUrgence(), alertes, s.getScoreConfiance(), s.getModeleIa(),
                s.getDateGeneration(), s.isValidee(), s.getCorrectionMedecin(), validateur,
                s.getDateValidation());
    }
}