package com.medicascan.controller;


import com.medicascan.dto.anamnese.AnamneseDto;
import com.medicascan.dto.anamnese.AnamneseResumeDto;
import com.medicascan.dto.medecin.PatientResumeDto;
import com.medicascan.dto.patient.PatientProfilDto;
import com.medicascan.security.UtilisateurPrincipal;
import com.medicascan.service.AnamneseService;
import com.medicascan.service.MedecinService;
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
    private final AnamneseService anamneseService;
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
    /** GET /api/medecin/anamneses/a-valider : ma file d'attente, les plus urgentes d'abord. */
    @GetMapping("/anamneses/a-valider")
    public List<AnamneseResumeDto> aValider(@AuthenticationPrincipal UtilisateurPrincipal moi) {
        return anamneseService.aValider(moi.getId());
    }

    /** GET /api/medecin/patients/{patientId}/anamneses : historique d'un de mes patients. */
    @GetMapping("/patients/{patientId}/anamneses")
    public List<AnamneseResumeDto> anamnesesDuPatient(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                                      @PathVariable("patientId") Long patientId) {
        return anamneseService.anamnesesDuPatient(moi.getId(), patientId);
    }

    /** GET /api/medecin/anamneses/{id} : anamnèse + synthèse IA complète. */
    @GetMapping("/anamneses/{id}")
    public AnamneseDto anamnese(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                @PathVariable("id") Long id) {
        return anamneseService.consulterPourMedecin(moi.getId(), id);
    }
}