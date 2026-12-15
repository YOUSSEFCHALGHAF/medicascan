package com.medicascan.repository;

import com.medicascan.entity.Allergie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllergieRepository extends JpaRepository<Allergie, Long> {

    List<Allergie> findByPatientId(Long patientId);
}