package com.medicascan.dto.scan;

/**
 * Informations extraites par le LLM à partir du texte OCR.
 * Les noms des champs sont aussi les clés du JSON demandé au modèle.
 */
public record ResultatIaMedicament(
        String nomCommercial,   // ex. "Doliprane"
        String dci,             // ex. "Paracétamol"
        String dosage,          // Ex. "1000 mg"
        String forme,           // ex. "Comprimé"
        String laboratoire,     // ex. "Sanofi"
        Double confiance        // auto-évaluation du modèle, entre 0 et1
) {
    /**
     * Les modèles renvoient parfois "", "null" ou "inconnu" au lieu de rien.
     * On remplace tout cela par un vrai null et on borne la confiance entre 0 et 1.
     */
    public ResultatIaMedicament nettoyer() {
        Double confianceBornee = confiance == null ? null : Math.max(0.0, Math.min(1.0, confiance));
        return new ResultatIaMedicament(vide(nomCommercial), vide(dci), vide(dosage),
                vide(forme), vide(laboratoire), confianceBornee);
    }

    private static String vide(String valeur) {
        if (valeur == null) {
            return null;
        }
        String t = valeur.trim();
        boolean absent = t.isEmpty() || t.equalsIgnoreCase("null") || t.equalsIgnoreCase("inconnu");
        return absent ? null : t;
    }
}