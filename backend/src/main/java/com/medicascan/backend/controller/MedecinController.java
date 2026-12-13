package com.medicascan.backend.controller;


import com.medicascan.backend.dto.PatientProfilDto;
import com.medicascan.backend.dto.PatientResumeDto;
import com.medicascan.backend.security.UtilisateurPrincipal;
import com.medicascan.backend.service.MedecinService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Réservé au rôle MEDECIN (voir SecurityConfig). */
@RestController
@RequestMapping("/api/medecin")
@RequiredArgsConstructor
public class MedecinController {

    private final MedecinService medecinService;

    /** GET /api/medecin/patients : les patients que je suis. */
    @GetMapping("/patients")
    public List<PatientResumeDto> mesPatients(@AuthenticationPrincipal UtilisateurPrincipal moi) {
        return medecinService.listerPatients(moi.getId());
    }

    /** GET /api/medecin/patients/{patientId}/dossier : dossier d'un de mes patients. */
    @GetMapping("/patients/{patientId}/dossier")
    public PatientProfilDto dossier(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                    @PathVariable("patientId") Long patientId) {
        return medecinService.consulterDossier(moi.getId(), patientId);
    }
}