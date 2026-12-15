package com.medicascan.controller;

import com.medicascan.dto.anamnese.AnamneseDto;
import com.medicascan.dto.anamnese.ValidationSyntheseRequest;
import com.medicascan.security.UtilisateurPrincipal;
import com.medicascan.service.AnamneseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/syntheses")
@RequiredArgsConstructor
public class SyntheseController {

    private final AnamneseService anamneseService;

    /** PUT /api/syntheses/{id}/validation : corriger (facultatif) et valider une synthèse IA. */
    @PutMapping("/{id}/validation")
    public AnamneseDto valider(@AuthenticationPrincipal UtilisateurPrincipal moi,
                               @PathVariable("id") Long id,
                               @Valid @RequestBody(required = false) ValidationSyntheseRequest requete) {
        return anamneseService.validerSynthese(moi.getId(), id, requete);
    }
}