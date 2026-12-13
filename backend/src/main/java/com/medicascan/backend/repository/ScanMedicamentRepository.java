package com.medicascan.backend.repository;

import com.medicascan.backend.entity.ScanMedicament;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScanMedicamentRepository extends JpaRepository<ScanMedicament, Long> {

    // Historique des scans d'un patient, du plus récent au plus ancien
    List<ScanMedicament> findByPatientIdOrderByDateScanDesc(Long patientId);
}