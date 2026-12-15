package com.medicascan.dto;



import com.medicascan.entity.Utilisateur;
import com.medicascan.entity.enums.Role;

import java.time.LocalDateTime;

/** Vue publique d'un utilisateur : jamais de mot de passe ici. */
public record UtilisateurDto(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        Role role,
        boolean actif,
        LocalDateTime dateCreation
) {
    public static UtilisateurDto depuis(Utilisateur u) {
        return new UtilisateurDto(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(),
                u.getTelephone(), u.getRole(), u.isActif(), u.getDateCreation());
    }
}