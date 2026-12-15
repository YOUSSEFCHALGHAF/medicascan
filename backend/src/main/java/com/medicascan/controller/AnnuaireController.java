package com.medicascan.controller;

import com.medicascan.dto.medecin.MedecinPublicDto;
import com.medicascan.service.PartageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/annuaire")
@RequiredArgsConstructor
public class AnnuaireController {

    private final PartageService partageService;

    /** GET /api/annuaire/medecins : choisir un médecin avec qui partager son dossier. */
    @GetMapping("/medecins")
    public List<MedecinPublicDto> medecins() {
        return partageService.annuaire();
    }
}