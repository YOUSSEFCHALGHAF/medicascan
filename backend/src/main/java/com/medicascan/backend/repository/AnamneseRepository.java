package com.medicascan.backend.repository;


import com.medicascan.backend.entity.Anamnese;
import com.medicascan.backend.entity.enums.StatutAnamnese;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnamneseRepository extends JpaRepository<Anamnese, Long> {

    List<Anamnese> findByPatientIdOrderByDateCreationDesc(Long patientId);

    // Ex. toutes les anamnèses SOUMISE en attente d'analyse par l'IA
    List<Anamnese> findByStatut(StatutAnamnese statut);
}