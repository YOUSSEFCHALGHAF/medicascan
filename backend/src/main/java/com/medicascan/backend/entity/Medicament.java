package com.medicascan.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "medicament")
@Getter
@Setter
@NoArgsConstructor
public class Medicament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nomCommercial;        // ex. "Doliprane"

    @Column(length = 150)
    private String dci;                  // Dénomination Commune Internationale, ex. "Paracétamol"

    @Column(length = 50)
    private String dosage;               // Ex. "1000 mg"

    @Column(length = 60)
    private String forme;                // ex. "Comprimé"

    @Column(length = 100)
    private String laboratoire;

    // Code-barres de la boîte (utilisé en V2), unique s'il est renseigné
    @Column(unique = true, length = 20)
    private String codeBarre;

    @Column(length = 100)
    private String classeTherapeutique;  // ex. "Antalgique"

    /** Constructeur pratique pour les données de test. */
    public Medicament(String nomCommercial, String dci, String dosage,
                      String forme, String laboratoire, String classeTherapeutique) {
        this.nomCommercial = nomCommercial;
        this.dci = dci;
        this.dosage = dosage;
        this.forme = forme;
        this.laboratoire = laboratoire;
        this.classeTherapeutique = classeTherapeutique;
    }
}