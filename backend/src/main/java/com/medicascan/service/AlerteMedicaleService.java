package com.medicascan.service;

import com.medicascan.dto.anamnese.ContexteClinique;
import com.medicascan.entity.enums.NiveauUrgence;
import com.medicascan.util.TexteUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AlerteMedicaleService {

    /** Un signe de gravité et les expressions qui peuvent le révéler. */
    record SigneDeGravite(String libelle, List<String> expressions) {
    }

    // Les expressions sont normalisées avant comparaison : accents et majuscules sans importance
    private static final List<SigneDeGravite> SIGNES = List.of(
            new SigneDeGravite("Douleur thoracique", List.of("douleur thoracique", "douleur à la poitrine",
                    "douleur dans la poitrine", "oppression thoracique", "serrement dans la poitrine")),
            new SigneDeGravite("Difficulté respiratoire", List.of("difficulté à respirer", "du mal à respirer",
                    "essouffl", "étouffe")),
            new SigneDeGravite("Perte de connaissance", List.of("perte de connaissance", "évanoui", "syncope")),
            new SigneDeGravite("Signe neurologique brutal", List.of("paralysie", "bouche de travers",
                    "difficulté à parler", "trouble de la parole")),
            new SigneDeGravite("Saignement important", List.of("vomi du sang", "vomissement de sang",
                    "crache du sang", "sang dans les selles", "hémorragie")),
            new SigneDeGravite("Convulsions", List.of("convulsion", "crise d'épilepsie")),
            new SigneDeGravite("Idées suicidaires", List.of("suicide", "suicider", "mettre fin à mes jours",
                    "envie de mourir"))
    );

    /** Cherche des signes de gravité dans le texte décrivant la situation actuelle. */
    public List<String> detecterSignesDeGravite(String texte) {
        String t = TexteUtils.normaliser(texte);
        if (t.isEmpty()) {
            return List.of();
        }
        return SIGNES.stream()
                .filter(signe -> signe.expressions().stream()
                        .anyMatch(expression -> t.contains(TexteUtils.normaliser(expression))))
                .map(signe -> "Signe de gravité possible : " + signe.libelle())
                .toList();
    }

    /** Un traitement en cours contient-il une substance à laquelle le patient est allergique ? */
    public List<String> detecterConflitsAllergiesTraitements(ContexteClinique contexte) {
        List<String> alertes = new ArrayList<>();
        for (String allergie : contexte.allergies()) {
            String substance = TexteUtils.normaliser(allergie);
            if (substance.isEmpty()) {
                continue;
            }
            for (ContexteClinique.TraitementInfo traitement : contexte.traitements()) {
                if (TexteUtils.normaliser(traitement.composition()).contains(substance)) {
                    alertes.add("Allergie déclarée à " + allergie
                            + " alors qu'un traitement en cours en contient : " + traitement.libelle());
                }
            }
        }
        return alertes;
    }

    /** Le plus élevé des deux niveaux (null = inconnu). */
    public static NiveauUrgence plusEleve(NiveauUrgence a, NiveauUrgence b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.ordinal() >= b.ordinal() ? a : b;   // FAIBLE < MOYEN < ELEVE (ordre de l'enum)
    }
}