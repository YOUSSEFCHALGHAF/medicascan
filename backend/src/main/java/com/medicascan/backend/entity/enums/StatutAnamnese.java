package com.medicascan.backend.entity.enums;

/** Cycle de vie d'une anamnèse. */
public enum StatutAnamnese {
    BROUILLON,   // en cours de saisie par le patient
    SOUMISE,     // envoyée, en attente de l'IA
    ANALYSEE,    // synthèse IA générée
    VALIDEE      // vérifiée par un médecin
}