package com.medicascan.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "medecin")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
@NoArgsConstructor
public class Medecin extends Utilisateur {

    @Column(length = 80)
    private String specialite;

    // Numéro d'inscription au Conseil de l'Ordre des médecins
    @Column(unique = true, length = 30)
    private String numeroOrdre;

    @Column(length = 120)
    private String etablissement;
}