package com.medicascan.dto.anamnese;

import com.medicascan.entity.Allergie;
import com.medicascan.entity.Anamnese;
import com.medicascan.entity.Medicament;
import com.medicascan.entity.Patient;
import com.medicascan.entity.TraitementEnCours;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Copie des données utiles à l'analyse, sans aucune donnée d'identité. */
public record ContexteClinique(
        Integer age,
        String sexe,
        String motifConsultation,
        String symptomes,
        String antecedentsPersonnels,
        String antecedentsFamiliaux,
        String modeDeVie,
        String texteLibre,
        List<String> allergies,            // Substances, ex. "Pénicilline"
        List<TraitementInfo> traitements   // traitements actifs uniquement
) {
    /** Libelle : pour le texte du LLM ; composition : pour la détection des conflits. */
    public record TraitementInfo(String libelle, String composition) {
    }

    /** À appeler dans une transaction (accède aux allergies et traitements du patient). */
    public static ContexteClinique depuis(Anamnese a) {
        Patient p = a.getPatient();
        Integer age = p.getDateNaissance() == null ? null
                : Period.between(p.getDateNaissance(), LocalDate.now()).getYears();

        List<String> allergies = p.getAllergies().stream()
                .map(Allergie::getSubstance)
                .toList();

        List<TraitementInfo> traitements = p.getTraitements().stream()
                .filter(TraitementEnCours::estActif)
                .map(t -> {
                    Medicament m = t.getMedicament();
                    String libelle = m.getNomCommercial() + " " + Objects.toString(m.getDosage(), "")
                            + (t.getPosologie() == null ? "" : " - " + t.getPosologie());
                    String composition = m.getNomCommercial() + " " + Objects.toString(m.getDci(), "")
                            + " " + Objects.toString(m.getClasseTherapeutique(), "");
                    return new TraitementInfo(libelle.trim(), composition);
                })
                .toList();

        return new ContexteClinique(age, p.getSexe(), a.getMotifConsultation(), a.getSymptomes(),
                a.getAntecedentsPersonnels(), a.getAntecedentsFamiliaux(), a.getModeDeVie(),
                a.getTexteLibre(), allergies, traitements);
    }

    /** Le dossier mis en forme pour le LLM. */
    public String versTexteAnonyme() {
        StringBuilder sb = new StringBuilder();
        ligne(sb, "PATIENT", descriptionPatient());
        ligne(sb, "MOTIF DE CONSULTATION", motifConsultation);
        ligne(sb, "SYMPTÔMES", symptomes);
        ligne(sb, "ANTÉCÉDENTS PERSONNELS", antecedentsPersonnels);
        ligne(sb, "ANTÉCÉDENTS FAMILIAUX", antecedentsFamiliaux);
        ligne(sb, "MODE DE VIE", modeDeVie);
        ligne(sb, "REMARQUES DU PATIENT", texteLibre);
        ligne(sb, "ALLERGIES DÉCLARÉES", allergies.isEmpty() ? null : String.join(", ", allergies));
        ligne(sb, "TRAITEMENTS EN COURS", traitements.isEmpty() ? null
                : traitements.stream().map(TraitementInfo::libelle).collect(Collectors.joining(" ; ")));
        return sb.toString();
    }

    /**
     * Ce que le patient décrit de sa situation ACTUELLE : utilisé pour détecter les signes de gravité.
     * Les antécédents sont exclus ("mon père a eu une douleur thoracique" n'est pas une urgence).
     */
    public String texteSituationActuelle() {
        return Stream.of(motifConsultation, symptomes, texteLibre)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
    }

    private String descriptionPatient() {
        String genre = "F".equals(sexe) ? "femme" : "M".equals(sexe) ? "homme" : "personne";
        return age == null ? genre + " (âge non renseigné)" : genre + " de " + age + " ans";
    }

    private static void ligne(StringBuilder sb, String titre, String valeur) {
        String texte = (valeur == null || valeur.isBlank()) ? "non renseigné" : valeur.trim();
        sb.append(titre).append(" : ").append(texte).append('\n');
    }
}