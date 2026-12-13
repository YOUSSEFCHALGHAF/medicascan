package com.medicascan.backend.entity;

import com.medicascan.backend.entity.enums.StatutScan;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "scan_medicament")
@Getter
@Setter
@NoArgsConstructor
public class ScanMedicament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Chemin du fichier image sur le serveur (l'image n'est pas stockée en base)
    @Column(nullable = false)
    private String cheminImage;

    // Texte brut lu par Tesseract (peut être long)
    @Column(columnDefinition = "TEXT")
    private String texteOcr;

    // Réponse JSON du LLM, stockée dans une colonne de type JSON de MySQL
    @Column(columnDefinition = "JSON")
    private String resultatIaJson;

    private Double scoreConfiance;   // entre 0 et1

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutScan statut = StatutScan.EN_COURS;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime dateScan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    // Médicament reconnu dans la base (null si non reconnu)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicament_id")
    private Medicament medicament;

    /** Le patient valide le résultat du scan. */
    public void confirmer() {
        if (statut != StatutScan.RECONNU) {
            throw new IllegalStateException("Seul un scan reconnu peut être confirmé");
        }
        this.statut = StatutScan.CONFIRME;
    }
}