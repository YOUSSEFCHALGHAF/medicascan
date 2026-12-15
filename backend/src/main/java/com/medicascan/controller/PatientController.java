package com.medicascan.controller;




import com.medicascan.dto.medecin.MedecinPublicDto;
import com.medicascan.dto.medecin.PartageRequest;
import com.medicascan.dto.patient.AllergieRequest;
import com.medicascan.dto.patient.MiseAJourProfilRequest;
import com.medicascan.dto.patient.PatientProfilDto;
import com.medicascan.security.UtilisateurPrincipal;
import com.medicascan.service.PartageService;
import com.medicascan.service.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Réservé au rôle PATIENT (voir SecurityConfig). */
@RestController
@RequestMapping("/api/patients/me")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;
    private final PartageService partageService;
    /** GET /api/patients/me : mon dossier. */
    @GetMapping
    public PatientProfilDto monProfil(@AuthenticationPrincipal UtilisateurPrincipal moi) {
        return patientService.getProfil(moi.getId());
    }

    /** PUT /api/patients/me : modifier mon profil. */
    @PutMapping
    public PatientProfilDto modifier(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                     @Valid @RequestBody MiseAJourProfilRequest requete) {
        return patientService.mettreAJour(moi.getId(), requete);
    }

    /** POST /api/patients/me/allergies : déclarer une allergie. */
    @PostMapping("/allergies")
    @ResponseStatus(HttpStatus.CREATED)
    public PatientProfilDto ajouterAllergie(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                            @Valid @RequestBody AllergieRequest requete) {
        return patientService.ajouterAllergie(moi.getId(), requete);
    }
    /** POST /api/patients/me/partages : partager mon dossier avec un médecin. */
    @PostMapping("/partages")
    @ResponseStatus(HttpStatus.CREATED)
    public MedecinPublicDto partager(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                     @Valid @RequestBody PartageRequest requete) {
        return partageService.partager(moi.getId(), requete);
    }

    /** GET /api/patients/me/medecins : les médecins qui ont accès à mon dossier. */
    @GetMapping("/medecins")
    public List<MedecinPublicDto> mesMedecins(@AuthenticationPrincipal UtilisateurPrincipal moi) {
        return partageService.mesMedecins(moi.getId());
    }
}