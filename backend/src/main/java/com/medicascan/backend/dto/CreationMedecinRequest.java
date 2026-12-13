package com.medicascan.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Les comptes médecin sont créés par l'admin (pas d'auto-inscription). */
public record CreationMedecinRequest(

        @NotBlank(message = "Le nom est obligatoire") @Size(max = 60)
        String nom,

        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 60)
        String prenom,

        @NotBlank(message = "L'e-mail est obligatoire")
        @Email(message = "Format d'e-mail invalide")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$",
                message = "8 caractères minimum, avec au moins une lettre et un chiffre")
        String motDePasse,

        @NotBlank(message = "La spécialité est obligatoire") @Size(max = 80)
        String specialite,

        @NotBlank(message = "Le numéro d'ordre est obligatoire") @Size(max = 30)
        String numeroOrdre,

        @Size(max = 120)
        String etablissement
) {
}