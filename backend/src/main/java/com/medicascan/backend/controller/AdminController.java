package com.medicascan.backend.controller;


import com.medicascan.backend.dto.ActivationRequest;
import com.medicascan.backend.dto.CreationMedecinRequest;
import com.medicascan.backend.dto.UtilisateurDto;
import com.medicascan.backend.security.UtilisateurPrincipal;
import com.medicascan.backend.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Réservé au rôle ADMIN (voir SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    /** GET /api/admin/utilisateurs : tous les comptes. */
    @GetMapping("/utilisateurs")
    public List<UtilisateurDto> utilisateurs() {
        return adminService.listerUtilisateurs();
    }

    /** POST /api/admin/medecins : créer un compte médecin. */
    @PostMapping("/medecins")
    @ResponseStatus(HttpStatus.CREATED)
    public UtilisateurDto creerMedecin(@Valid @RequestBody CreationMedecinRequest requete) {
        return adminService.creerMedecin(requete);
    }

    /** PUT /api/admin/utilisateurs/{id}/activation : activer ou désactiver un compte. */
    @PutMapping("/utilisateurs/{id}/activation")
    public UtilisateurDto activation(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                     @PathVariable("id") Long id,
                                     @Valid @RequestBody ActivationRequest requete) {
        return adminService.changerActivation(moi.getId(), id, requete.actif());
    }
}