package com.medicascan.dto.scan;

import com.medicascan.entity.ScanMedicament;
import com.medicascan.entity.enums.StatutScan;

import java.time.LocalDateTime;

public record ScanResumeDto(
        Long id,
        LocalDateTime dateScan,
        StatutScan statut,
        String medicament,
        Double scoreConfiance
) {
    public static ScanResumeDto depuis(ScanMedicament s) {
        String nom = s.getMedicament() == null ? null
                : s.getMedicament().getNomCommercial() + " " + s.getMedicament().getDosage();
        return new ScanResumeDto(s.getId(), s.getDateScan(), s.getStatut(), nom, s.getScoreConfiance());
    }
}