package com.medicascan.service;

import com.medicascan.dto.scan.ResultatIaMedicament;
import com.medicascan.entity.Medicament;
import com.medicascan.repository.MedicamentRepository;
import com.medicascan.util.TexteUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RechercheMedicamentService {

    static final double SEUIL_SIMILARITE = 0.75;
    private static final long TAILLE_MAX_RECHERCHE_COMPLETE = 2000;

    private final MedicamentRepository medicamentRepository;

    /** Un médicament de la base et sa ressemblance (0 à 1) avec le nom lu. */
    public record Correspondance(Medicament medicament, double similarite) {
    }

    public Optional<Correspondance> trouver(ResultatIaMedicament lecture) {
        String nom = lecture.nomCommercial();
        if (nom == null || TexteUtils.normaliser(nom).length() < 3) {
            return Optional.empty();
        }

        // 1. Nom exact
        List<Medicament> candidats = new ArrayList<>(medicamentRepository.trouverParNomExact(nom));

        // 2. Mêmes premières lettres dans le nom ou la DCI
        if (candidats.isEmpty()) {
            String debutNom = debut(nom);
            String debutDci = lecture.dci() == null ? debutNom : debut(lecture.dci());
            candidats.addAll(medicamentRepository
                    .findTop10ByNomCommercialContainingIgnoreCaseOrDciContainingIgnoreCase(debutNom, debutDci));
        }

        // 3. Petite base : on compare avec tout
        if (candidats.isEmpty() && medicamentRepository.count() <= TAILLE_MAX_RECHERCHE_COMPLETE) {
            candidats.addAll(medicamentRepository.findAll());
        }

        // Le plus ressemblant au-dessus du seuil ; le bon dosage départage les ex aequo
        return candidats.stream()
                .map(m -> new Correspondance(m, TexteUtils.similarite(nom, m.getNomCommercial())))
                .filter(c -> c.similarite() >= SEUIL_SIMILARITE)
                .max(Comparator.comparingDouble(c -> c.similarite() + bonusDosage(lecture, c.medicament())));
    }

    private double bonusDosage(ResultatIaMedicament lecture, Medicament m) {
        boolean memeDosage = lecture.dosage() != null && m.getDosage() != null
                && TexteUtils.normaliserDosage(lecture.dosage())
                .equals(TexteUtils.normaliserDosage(m.getDosage()));
        return memeDosage ? 0.1 : 0.0;
    }

    private String debut(String texte) {
        String n = TexteUtils.normaliser(texte);
        return n.substring(0, Math.min(4, n.length()));
    }
}