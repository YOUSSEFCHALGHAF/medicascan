package com.medicascan.backend.entity;

import com.medicascan.backend.entity.enums.StatutAnamnese;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "anamnese")
@Getter
@Setter
@NoArgsConstructor
public class Anamnese {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(nullable = false)
    private String motifConsultation;

    @Column(columnDefinition = "TEXT")
    private String symptomes;

    @Column(columnDefinition = "TEXT")
    private String antecedentsPersonnels;

    @Column(columnDefinition = "TEXT")
    private String antecedentsFamiliaux;

    @Column(columnDefinition = "TEXT")
    private String modeDeVie;        // tabac, alcool, activité physique...

    @Column(columnDefinition = "TEXT")
    private String texteLibre;       // ce que le patient veut ajouter

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutAnamnese statut = StatutAnamnese.BROUILLON;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    // Composition 1 — 0..1 : la synthèse est supprimée avec l'anamnèse
    @OneToOne(mappedBy = "anamnese", cascade = CascadeType.ALL, orphanRemoval = true)
    private SyntheseIA synthese;

    /** Le patient envoie son anamnèse : elle ne peut plus être modifiée. */
    public void soumettre() {
        if (statut != StatutAnamnese.BROUILLON) {
            throw new IllegalStateException("Cette anamnèse a déjà été soumise");
        }
        this.statut = StatutAnamnese.SOUMISE;
    }

    /** Rattache la synthèse en remplissant les deux côtés de la relation. */
    public void setSynthese(SyntheseIA synthese) {
        this.synthese = synthese;
        if (synthese != null) {
            synthese.setAnamnese(this);
            this.statut = StatutAnamnese.ANALYSEE;
        }
    }
}