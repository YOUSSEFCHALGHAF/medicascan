package com.medicascan.repository;

import com.medicascan.entity.Anamnese;
import com.medicascan.entity.enums.StatutAnamnese;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnamneseRepository extends JpaRepository<Anamnese, Long> {

    List<Anamnese> findByPatientIdOrderByDateCreationDesc(Long patientId);

    List<Anamnese> findByStatut(StatutAnamnese statut);

    // Une anamnèse, seulement si elle appartient à ce patient
    Optional<Anamnese> findByIdAndPatientId(Long id, Long patientId);

    // Anamnèses d'un statut donné, pour les patients que suit ce médecin (sous-requête)
    @Query("""
            SELECT a FROM Anamnese a
            WHERE a.statut = :statut
              AND a.patient.id IN (
                  SELECT c.patient.id FROM Consultation c WHERE c.medecin.id = :medecinId)
            ORDER BY a.dateCreation DESC
            """)
    List<Anamnese> trouverParStatutPourMedecin(@Param("medecinId") Long medecinId,
                                               @Param("statut") StatutAnamnese statut);
}