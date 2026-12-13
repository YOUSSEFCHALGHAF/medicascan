package com.medicascan.backend.repository;

import com.medicascan.backend.entity.Allergie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllergieRepository extends JpaRepository<Allergie, Long> {

    List<Allergie> findByPatientId(Long patientId);
}