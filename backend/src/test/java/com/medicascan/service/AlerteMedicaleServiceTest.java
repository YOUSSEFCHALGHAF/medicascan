package com.medicascan.service;

import com.medicascan.dto.anamnese.ContexteClinique;
import com.medicascan.entity.enums.NiveauUrgence;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AlerteMedicaleServiceTest {

    private final AlerteMedicaleService service = new AlerteMedicaleService();

    @Test
    void detecteUneDouleurThoraciqueMemeSansAccentsNiMinuscules() {
        assertThat(service.detecterSignesDeGravite("J'ai une DOULEUR A LA POITRINE depuis ce matin"))
                .containsExactly("Signe de gravité possible : Douleur thoracique");
    }

    @Test
    void neDetecteRienPourUnRhume() {
        assertThat(service.detecterSignesDeGravite("Nez qui coule et mal de gorge depuis 2 jours"))
                .isEmpty();
    }

    @Test
    void detecteUnConflitAllergieTraitement() {
        ContexteClinique contexte = new ContexteClinique(36, "F", "Contrôle", null, null, null, null, null,
                List.of("Pénicilline"),
                List.of(new ContexteClinique.TraitementInfo("Augmentin 1 g/125 mg",
                        "Augmentin Amoxicilline + acide clavulanique Antibiotique (pénicilline)")));

        assertThat(service.detecterConflitsAllergiesTraitements(contexte)).hasSize(1);
    }

    @Test
    void garderLeNiveauDUrgenceLePlusEleve() {
        assertThat(AlerteMedicaleService.plusEleve(NiveauUrgence.FAIBLE, NiveauUrgence.ELEVE))
                .isEqualTo(NiveauUrgence.ELEVE);
        assertThat(AlerteMedicaleService.plusEleve(null, NiveauUrgence.MOYEN))
                .isEqualTo(NiveauUrgence.MOYEN);
    }
}