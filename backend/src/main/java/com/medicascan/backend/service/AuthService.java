package com.medicascan.backend.service;


import com.medicascan.backend.dto.AuthResponse;
import com.medicascan.backend.dto.ConnexionRequest;
import com.medicascan.backend.dto.InscriptionRequest;
import com.medicascan.backend.dto.UtilisateurDto;
import com.medicascan.backend.entity.Patient;
import com.medicascan.backend.entity.Utilisateur;
import com.medicascan.backend.entity.enums.Role;
import com.medicascan.backend.exception.ConflitException;
import com.medicascan.backend.exception.RessourceIntrouvableException;
import com.medicascan.backend.repository.UtilisateurRepository;
import com.medicascan.backend.security.JwtService;
import com.medicascan.backend.security.UtilisateurPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    /** Inscription d'un patient : crée le compte et le connecte directement. */
    @Transactional
    public AuthResponse inscrirePatient(InscriptionRequest requete) {
        String email = normaliser(requete.email());
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ConflitException("Un compte existe déjà avec cet e-mail");
        }

        Patient patient = new Patient();
        patient.setNom(requete.nom().trim());
        patient.setPrenom(requete.prenom().trim());
        patient.setEmail(email);
        patient.setMotDePasse(passwordEncoder.encode(requete.motDePasse()));
        patient.setRole(Role.PATIENT);
        patient.setTelephone(requete.telephone());
        patient.setDateNaissance(requete.dateNaissance());
        patient.setSexe(requete.sexe());
        patient.setGroupeSanguin(requete.groupeSanguin());

        Patient enregistre = utilisateurRepository.save(patient);
        log.info("Nouveau patient inscrit : id={}", enregistre.getId());
        return construireReponse(enregistre);
    }

    /** Connexion : Spring Security vérifie e-mail, mot de passe et compte actif. */
    @Transactional(readOnly = true)
    public AuthResponse connecter(ConnexionRequest requete) {
        // Lᵉve BadCredentialsException ou DisabledException en cas d'échec
        Authentication authentification = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normaliser(requete.email()), requete.motDePasse()));

        UtilisateurPrincipal principal = (UtilisateurPrincipal) authentification.getPrincipal();
        Utilisateur utilisateur = utilisateurRepository.findById(principal.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
        if (!utilisateur.isActif()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte désactivé");
        }
        return construireReponse(utilisateur);
    }

    /** Informations de l'utilisateur connecté. */
    @Transactional(readOnly = true)
    public UtilisateurDto moi(Long utilisateurId) {
        return utilisateurRepository.findById(utilisateurId)
                .map(UtilisateurDto::depuis)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
    }

    private AuthResponse construireReponse(Utilisateur utilisateur) {
        String token = jwtService.genererToken(new UtilisateurPrincipal(utilisateur));
        return new AuthResponse(token, "Bearer",
                jwtService.getDureeValiditeMs() / 1000,
                UtilisateurDto.depuis(utilisateur));
    }

    /** "Amira@Mail.TN " et "amira@mail.tn" doivent être le même compte. */
    private String normaliser(String email) {
        return email.trim().toLowerCase();
    }
}