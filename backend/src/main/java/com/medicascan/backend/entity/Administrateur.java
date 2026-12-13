package com.medicascan.backend.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "administrateur")
@PrimaryKeyJoinColumn(name = "id")
@NoArgsConstructor
public class Administrateur extends Utilisateur {
    // Aucun champ supplémentaire : le rôle ADMIN suffit
}