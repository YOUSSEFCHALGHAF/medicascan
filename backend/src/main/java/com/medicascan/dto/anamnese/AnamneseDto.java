package com.medicascan.dto.anamnese;

import com.medicascan.entity.Anamnese;
import com.medicascan.entity.Patient;
import com.medicascan.entity.enums.StatutAnamnese;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

public record AnamneseDto(
        Long id,
        LocalDateTime dateCreation,
        StatutAnamnese statut,
        Long patientId,
        String patient,
        Integer agePatient,
        String motifConsultation,
        String symptomes,
        String antecedentsPersonnels,
        String antecedentsFamiliaux,
        String modeDeVie,
        String texteLibre,
        SyntheseDto synthese,          // null tant que le patient n'a pas le droit de la voir
        String messageUrgence          // rempli seulement si l'urgence est élevée
) {
    public static AnamneseDto depuis(Anamnese a, SyntheseDto synthese, String messageUrgence) {
        Patient p = a.getPatient();
        Integer age = p.getDateNaissance() == null ? null
                : Period.between(p.getDateNaissance(), LocalDate.now()).getYears();
        return new AnamneseDto(a.getId(), a.getDateCreation(), a.getStatut(), p.getId(),
                p.getPrenom() + " " + p.getNom(), age, a.getMotifConsultation(), a.getSymptomes(),
                a.getAntecedentsPersonnels(), a.getAntecedentsFamiliaux(), a.getModeDeVie(),
                a.getTexteLibre(), synthese, messageUrgence);
    }
}