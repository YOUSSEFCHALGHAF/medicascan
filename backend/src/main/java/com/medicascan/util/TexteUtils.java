package com.medicascan.util;

import java.text.Normalizer;

/** Outils de comparaison de textes tolérants aux erreurs d'OCR. */
public final class TexteUtils {

    private TexteUtils() {
        // classe utilitaire : pas d'instance
    }

    /** "Paracétamol 1000 MG" devient "paracetamol1000mg". */
    public static String normaliser(String texte) {
        if (texte == null) {
            return "";
        }
        // Décompose "é" en "e" + accent, puis supprime les accents (\p{M})
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    /** "1 000 MG" devient "1000mg", "1,5 g" devient "1.5g". */
    public static String normaliserDosage(String dosage) {
        if (dosage == null) {
            return "";
        }
        return dosage.toLowerCase().replace(",", ".").replaceAll("\\s+", "");
    }

    /** Nombre minimal d'ajouts, suppressions ou remplacements de lettres entre a et b. */
    public static int distanceLevenshtein(String a, String b) {
        int[] precedent = new int[b.length() + 1];
        int[] courant = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            precedent[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            courant[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cout = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                courant[j] = Math.min(
                        Math.min(courant[j - 1] + 1,      // ajout
                                precedent[j] + 1),       // suppression
                        precedent[j - 1] + cout);         // remplacement
            }
            int[] temp = precedent;
            precedent = courant;
            courant = temp;
        }
        return precedent[b.length()];
    }

    /** Similarité entre 0 (rien à voir) et 1 (identiques), après normalisation. */
    public static double similarite(String a, String b) {
        String x = normaliser(a);
        String y = normaliser(b);
        if (x.isEmpty() || y.isEmpty()) {
            return 0.0;
        }
        int longueurMax = Math.max(x.length(), y.length());
        return 1.0 - (double) distanceLevenshtein(x, y) / longueurMax;
    }

    /** Nombre de lettres et chiffres : sert à savoir si l'OCR a lu quelque chose. */
    public static int compterCaracteresUtiles(String texte) {
        return normaliser(texte).length();
    }
}