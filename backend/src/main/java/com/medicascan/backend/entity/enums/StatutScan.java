package com.medicascan.backend.entity.enums;

/** Résultat de l'analyse d'une photo de médicament. */
public enum StatutScan {
    EN_COURS,      // image reçue, analyse en cours
    RECONNU,       // l'IA a identifié un médicament
    NON_RECONNU,   // texte illisible ou médicament inconnu
    CONFIRME       // le patient a validé le résultat
}