package com.medicascan.repository;


import com.medicascan.entity.Consultation;
import com.medicascan.entity.Medecin;
import com.medicascan.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {

    // Règle de sécurité : un médecin ne voit un dossier que s'il suit ce patient
    boolean existsByPatientIdAndMedecinId(Long patientId, Long medecinId);

    // Liste des patients suivis par un médecin (sans doublons)
    @Query("SELECT DISTINCT c.patient FROM Consultation c WHERE c.medecin.id = :medecinId")
    List<Patient> trouverPatientsDuMedecin(@Param("medecinId") Long medecinId);
    // Évite de créer deux fois le même partage
    boolean existsByPatientIdAndMedecinIdAndAnamneseId(Long patientId, Long medecinId, Long anamneseId);

    // Les médecins avec qui un patient a partagé son dossier
    @Query("SELECT DISTINCT c.medecin FROM Consultation c WHERE c.patient.id = :patientId")
    List<Medecin> trouverMedecinsDuPatient(@Param("patientId") Long patientId);
}