package com.medicascan.backend.entity;

import com.medicascan.backend.entity.enums.Severite;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "allergie")
@Getter
@Setter
@NoArgsConstructor
public class Allergie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String substance;   // ex. "Pénicilline"

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Severite severite;

    // Côté propriétaire de la relation : crée la colonne patient_id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    public Allergie(String substance, Severite severite) {
        this.substance = substance;
        this.severite = severite;
    }
}