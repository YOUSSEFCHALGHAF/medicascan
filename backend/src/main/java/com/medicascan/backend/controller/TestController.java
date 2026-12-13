package com.medicascan.backend.controller;

import com.medicascan.backend.repository.ConsultationRepository;
import com.medicascan.backend.repository.MedicamentRepository;
import com.medicascan.backend.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController                 // chaque méthode renvoie du JSON
@RequestMapping("/api/test")    // préfixe commun des URL
@RequiredArgsConstructor
public class TestController {

    private final MedicamentRepository medicamentRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ConsultationRepository consultationRepository;

    /** GET /api/test/stats : nombre d'enregistrements dans la base. */
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Object> resultat = new LinkedHashMap<>();
        resultat.put("application", "MedicaScan");
        resultat.put("statut", "OK");
        resultat.put("medicaments", medicamentRepository.count());
        resultat.put("utilisateurs", utilisateurRepository.count());
        resultat.put("consultations", consultationRepository.count());
        resultat.put("heureServeur", LocalDateTime.now().toString());
        return resultat;
    }

    /** GET /api/test/medicaments ?q=parac : recherche dans le nom ou la DCI. */
    @GetMapping("/medicaments")
    public List<String> rechercher(@RequestParam(name = "q", defaultValue = "") String q) {
        return medicamentRepository
                .findTop10ByNomCommercialContainingIgnoreCaseOrDciContainingIgnoreCase(q, q)
                .stream()
                .map(m -> m.getNomCommercial() + " " + m.getDosage() + " - " + m.getDci())
                .toList();
    }
}