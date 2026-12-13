package com.medicascan.backend.repository;

import com.medicascan.backend.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    // Connexion : retrouver un compte par son e-mail
    Optional<Utilisateur> findByEmail(String email);

    // Inscription : refuser un e-mail déjà utilisé
    boolean existsByEmail(String email);
}