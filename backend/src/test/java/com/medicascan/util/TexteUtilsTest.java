package com.medicascan.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TexteUtilsTest {

    @Test
    void normaliseAccentsMajusculesEtEspaces() {
        assertThat(TexteUtils.normaliser("Paracétamol 1000 MG")).isEqualTo("paracetamol1000mg");
    }

    @Test
    void calculeLaDistanceDeLevenshtein() {
        assertThat(TexteUtils.distanceLevenshtein("chat", "chats")).isEqualTo(1);
        assertThat(TexteUtils.distanceLevenshtein("kitten", "sitting")).isEqualTo(3);
    }

    @Test
    void tolereUneErreurOcr() {
        // 0 (zéro) lu à la place de O : 1 lettre fausse sur 9
        assertThat(TexteUtils.similarite("D0LIPRANE", "Doliprane")).isGreaterThanOrEqualTo(0.85);
    }

    @Test
    void distingueDeuxMedicamentsDifferents() {
        assertThat(TexteUtils.similarite("Doliprane", "Augmentin")).isLessThan(0.5);
    }

    @Test
    void normaliseLesDosages() {
        assertThat(TexteUtils.normaliserDosage("1 000 MG")).isEqualTo("1000mg");
    }

    @Test
    void gereLesTextesVides() {
        assertThat(TexteUtils.compterCaracteresUtiles("  \n  ")).isZero();
        assertThat(TexteUtils.similarite("", "Doliprane")).isZero();
    }
}