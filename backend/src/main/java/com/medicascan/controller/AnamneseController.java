package com.medicascan.controller;

import com.medicascan.dto.anamnese.AnamneseDto;
import com.medicascan.dto.anamnese.AnamneseRequest;
import com.medicascan.dto.anamnese.AnamneseResumeDto;
import com.medicascan.security.UtilisateurPrincipal;
import com.medicascan.service.AnamneseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/anamneses")
@RequiredArgsConstructor
public class AnamneseController {

    private final AnamneseService anamneseService;

    /** POST /api/anamneses : créer un brouillon. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnamneseDto creer(@AuthenticationPrincipal UtilisateurPrincipal moi,
                             @Valid @RequestBody AnamneseRequest requete) {
        return anamneseService.creer(moi.getId(), requete);
    }

    /** PUT /api/anamneses/{id} : modifier un brouillon. */
    @PutMapping("/{id}")
    public AnamneseDto modifier(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                @PathVariable("id") Long id,
                                @Valid @RequestBody AnamneseRequest requete) {
        return anamneseService.modifier(moi.getId(), id, requete);
    }

    /** POST /api/anamneses/{id}/soumission : soumettre et lancer l'analyse IA. */
    @PostMapping("/{id}/soumission")
    public AnamneseDto soumettre(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                 @PathVariable("id") Long id) {
        return anamneseService.soumettre(moi.getId(), id);
    }

    /** GET /api/anamneses : mes anamnèses. */
    @GetMapping
    public List<AnamneseResumeDto> mesAnamneses(@AuthenticationPrincipal UtilisateurPrincipal moi) {
        return anamneseService.mesAnamneses(moi.getId());
    }

    /** GET /api/anamneses/{id} : détail d'une de mes anamnèses. */
    @GetMapping("/{id}")
    public AnamneseDto detail(@AuthenticationPrincipal UtilisateurPrincipal moi,
                              @PathVariable("id") Long id) {
        return anamneseService.consulterPourPatient(moi.getId(), id);
    }
}