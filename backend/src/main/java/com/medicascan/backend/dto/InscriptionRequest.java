package com.medicascan.backend.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** Données envoyées par un patient qui crée son compte. */
public record InscriptionRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 60, message = "60 caractères maximum")
        String nom,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 60, message = "60 caractères maximum")
        String prenom,

        @NotBlank(message = "L'e-mail est obligatoire")
        @Email(message = "Format d'e-mail invalide")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$",
                message = "8 caractères minimum, avec au moins une lettre et un chiffre")
        String motDePasse,

        @Size(max = 20, message = "20 caractères maximum")
        String telephone,

        @Past(message = "La date de naissance doit être dans le passé")
        LocalDate dateNaissance,

        @Pattern(regexp = "^[MF]$", message = "Valeurs acceptées : M ou F")
        String sexe,

        @Pattern(regexp = "^(A|B|AB|O)[+-]$", message = "Groupe sanguin invalide (ex. A+, O-)")
        String groupeSanguin
) {
}