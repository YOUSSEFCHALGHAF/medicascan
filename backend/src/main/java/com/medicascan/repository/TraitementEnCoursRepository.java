package com.medicascan.repository;

import com.medicascan.entity.TraitementEnCours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TraitementEnCoursRepository extends JpaRepository<TraitementEnCours, Long> {

    List<TraitementEnCours> findByPatientId(Long patientId);
}