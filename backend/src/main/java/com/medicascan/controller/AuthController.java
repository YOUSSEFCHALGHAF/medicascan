package com.medicascan.controller;


import com.medicascan.dto.UtilisateurDto;
import com.medicascan.dto.auth.AuthResponse;
import com.medicascan.dto.auth.ConnexionRequest;
import com.medicascan.dto.auth.InscriptionRequest;
import com.medicascan.security.UtilisateurPrincipal;
import com.medicascan.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** POST /api/auth/register : inscription d'un patient (public). */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse inscrire(@Valid @RequestBody InscriptionRequest requete) {
        return authService.inscrirePatient(requete);
    }

    /** POST /api/auth/login : connexion (public). */
    @PostMapping("/login")
    public AuthResponse connecter(@Valid @RequestBody ConnexionRequest requete) {
        return authService.connecter(requete);
    }

    /** GET /api/auth/me : qui suis-je ? (tout utilisateur connecté). */
    @GetMapping("/me")
    public UtilisateurDto moi(@AuthenticationPrincipal UtilisateurPrincipal moi) {
        return authService.moi(moi.getId());
    }
}