package com.medicascan.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "traitement_en_cours")
@Getter
@Setter
@NoArgsConstructor
public class TraitementEnCours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 150)
    private String posologie;   // Ex. "1 comprimé matin et soir"

    private LocalDate dateDebut;

    private LocalDate dateFin;  // null = traitement toujours en cours

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicament_id", nullable = false)
    private Medicament medicament;

    /** Un traitement est actif s'il n'a pas de date de fin ou si elle est future. */
    public boolean estActif() {
        return dateFin == null || !dateFin.isBefore(LocalDate.now());
    }
}