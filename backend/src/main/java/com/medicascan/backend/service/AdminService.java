package com.medicascan.backend.service;


import com.medicascan.backend.dto.CreationMedecinRequest;
import com.medicascan.backend.dto.UtilisateurDto;
import com.medicascan.backend.entity.Medecin;
import com.medicascan.backend.entity.Utilisateur;
import com.medicascan.backend.entity.enums.Role;
import com.medicascan.backend.exception.ConflitException;
import com.medicascan.backend.exception.RegleMetierException;
import com.medicascan.backend.exception.RessourceIntrouvableException;
import com.medicascan.backend.repository.MedecinRepository;
import com.medicascan.backend.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final UtilisateurRepository utilisateurRepository;
    private final MedecinRepository medecinRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UtilisateurDto> listerUtilisateurs() {
        return utilisateurRepository.findAll(Sort.by("id")).stream()
                .map(UtilisateurDto::depuis)
                .toList();
    }

    @Transactional
    public UtilisateurDto creerMedecin(CreationMedecinRequest requete) {
        String email = requete.email().trim().toLowerCase();
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ConflitException("Un compte existe déjà avec cet e-mail");
        }
        if (medecinRepository.findByNumeroOrdre(requete.numeroOrdre().trim()).isPresent()) {
            throw new ConflitException("Ce numéro d'ordre est déjà utilisé");
        }

        Medecin medecin = new Medecin();
        medecin.setNom(requete.nom().trim());
        medecin.setPrenom(requete.prenom().trim());
        medecin.setEmail(email);
        medecin.setMotDePasse(passwordEncoder.encode(requete.motDePasse()));
        medecin.setRole(Role.MEDECIN);
        medecin.setSpecialite(requete.specialite().trim());
        medecin.setNumeroOrdre(requete.numeroOrdre().trim());
        medecin.setEtablissement(requete.etablissement());

        Medecin enregistre = utilisateurRepository.save(medecin);
        log.info("Médecin créé par l'admin : id={}", enregistre.getId());
        return UtilisateurDto.depuis(enregistre);
    }

    @Transactional
    public UtilisateurDto changerActivation(Long adminId, Long utilisateurId, boolean actif) {
        if (adminId.equals(utilisateurId) && !actif) {
            throw new RegleMetierException("Vous ne pouvez pas désactiver votre propre compte");
        }
        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
        utilisateur.setActif(actif);
        log.info("Compte {} : actif={}", utilisateurId, actif);
        return UtilisateurDto.depuis(utilisateur);
    }
}