package com.medicascan.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "patient")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
@NoArgsConstructor
public class Patient extends Utilisateur {

    private LocalDate dateNaissance;

    @Column(length = 10)
    private String sexe;           // "M" ou "F"

    @Column(length = 5)
    private String groupeSanguin;  // ex. "A+", "O-"

    private Double poids;          // en kg

    private Double taille;         // en cm

    // Un patient déclare plusieurs allergies (composition : supprimées avec lui).
    @OneToMany(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Allergie> allergies = new ArrayList<>();

    // Un patient suit plusieurs traitements (composition).
    @OneToMany(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TraitementEnCours> traitements = new ArrayList<>();

    /** Ajoute une allergie en remplissant les deux côtés de la relation. */
    public void ajouterAllergie(Allergie allergie) {
        allergies.add(allergie);
        allergie.setPatient(this);
    }

    /** Ajoute un traitement en remplissant les deux côtés de la relation. */
    public void ajouterTraitement(TraitementEnCours traitement) {
        traitements.add(traitement);
        traitement.setPatient(this);
    }
}