package com.medicascan.repository;

import com.medicascan.entity.ScanMedicament;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScanMedicamentRepository extends JpaRepository<ScanMedicament, Long> {

    // Historique des scans d'un patient, du plus récent au plus ancien
    List<ScanMedicament> findByPatientIdOrderByDateScanDesc(Long patientId);
}