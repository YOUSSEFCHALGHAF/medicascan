package com.medicascan.backend.dto;

/** Réponse après une inscription ou une connexion réussie. */
public record AuthResponse(
        String token,
        String type,                 // toujours "Bearer"
        long expireDansSecondes,
        UtilisateurDto utilisateur
) {
}