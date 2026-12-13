package com.medicascan.backend.entity;


import com.medicascan.backend.entity.enums.NiveauUrgence;
import com.medicascan.backend.entity.enums.StatutAnamnese;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "synthese_ia")
@Getter
@Setter
@NoArgsConstructor
public class SyntheseIA {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Résumé lisible pour le médecin
    @Column(columnDefinition = "TEXT")
    private String resume;

    // Données structurées produites par le LLM (JSON)
    @Column(columnDefinition = "JSON")
    private String donneesStructureesJson;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private NiveauUrgence niveauUrgence;

    // Alertes détectées (allergie, interaction...), une par ligne
    @Column(columnDefinition = "TEXT")
    private String alertes;

    @Column(length = 80)
    private String modeleIa;          // Ex. "llama3.1 :8b" : traçabilité

    private Double scoreConfiance;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime dateGeneration;

    @Column(nullable = false)
    private boolean validee = false;

    @Column(columnDefinition = "TEXT")
    private String correctionMedecin;

    private LocalDateTime dateValidation;

    // Côté propriétaire de la relation 1-1 : colonne anamnese_id
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "anamnese_id", nullable = false, unique = true)
    private Anamnese anamnese;

    // Médecin qui a validé (null tant que non validée)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medecin_validateur_id")
    private Medecin medecinValidateur;

    /** Le médecin valide la synthèse, avec une correction éventuelle. */
    public void valider(Medecin medecin, String correction) {
        this.validee = true;
        this.medecinValidateur = medecin;
        this.correctionMedecin = correction;
        this.dateValidation = LocalDateTime.now();
        this.anamnese.setStatut(StatutAnamnese.VALIDEE);
    }
}