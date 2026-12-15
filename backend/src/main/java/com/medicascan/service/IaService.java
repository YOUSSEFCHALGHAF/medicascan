package com.medicascan.service;

import com.medicascan.dto.anamnese.ResultatSyntheseIa;
import com.medicascan.dto.scan.ResultatIaMedicament;
import com.medicascan.exception.ServiceIaIndisponibleException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class IaService {

    // ===================== Prompt 1 : emballage (étape 5, inchangé) =====================
    private static final String INSTRUCTIONS_EMBALLAGE = """
            Tu es un assistant pharmaceutique qui lit des emballages de médicaments.
            On te donne le texte lu par OCR sur une boîte. Ce texte contient souvent
            des erreurs de lecture : 0 au lieu de O, 1 au lieu de l, 3 au lieu de e,
            lettres collées ou mots coupés.

            Ta mission : extraire les informations du médicament.
            Règles :
            - nomCommercial : le nom de marque (ex. Doliprane), corrigé, avec une majuscule.
            - dci : la ou les molécules actives, en français (ex. Paracétamol).
            - dosage : quantité de principe actif avec son unité (ex. 1000 mg, 1 g/125 mg).
            - forme : forme galénique (ex. Comprimé, Gélule, Sirop, Sachet).
            - laboratoire : le fabricant s'il apparaît dans le texte.
            - confiance : un nombre entre 0 et 1 qui indique ta certitude globale.
            - Si une information n'apparaît pas dans le texte, laisse le champ vide.
            - N'invente JAMAIS une information absente du texte.
            - Si le texte ne décrit pas un médicament, laisse nomCommercial vide et mets confiance à 0.
            """;

    // ===================== Prompt 2 : synthèse d'anamnèse (étape 6) =====================
    private static final String INSTRUCTIONS_SYNTHESE = """
            Tu es un assistant de documentation médicale. Tu aides un médecin en résumant
            l'anamnèse qu'un patient a saisie lui-même dans une application.

            Règles impératives :
            - Tu n'es pas médecin : ne pose AUCUN diagnostic, ne propose AUCUN traitement ni posologie.
            - Utilise uniquement les informations fournies. N'invente rien.
            - Rédige en français, de façon factuelle et concise, avec le vocabulaire médical courant.

            Champs à remplir :
            - resume : 3 à 5 phrases pour le médecin (profil, motif, symptômes clés, éléments notables).
            - motifPrincipal : le motif de consultation en quelques mots.
            - symptomes : liste courte des symptômes rapportés, avec leur durée si elle est précisée.
            - antecedents : antécédents personnels et familiaux pertinents.
            - facteursDeRisque : éléments du mode de vie ou du terrain qui comptent (tabac, alcool, sédentarité...).
            - pointsDeVigilance : ce qui mérite l'attention du médecin (associations de symptômes,
              incohérences, informations importantes manquantes, allergies à garder en tête).
            - questionsASuggerer : 2 à 4 questions que le médecin pourrait poser pour compléter l'anamnèse.
            - niveauUrgence : FAIBLE, MOYEN ou ELEVE. ELEVE si le texte évoque un signe de gravité :
              douleur thoracique, difficulté à respirer, perte de connaissance, signe neurologique brutal
              (paralysie, trouble de la parole), saignement important, convulsions, idées suicidaires.
              En cas d'hésitation entre deux niveaux, choisis le plus élevé.
            - confiance : nombre entre 0 et 1 sur la qualité de ta synthèse (faible si les informations
              sont pauvres ou contradictoires).
            - Une liste sans élément reste vide.
            """;

    /** Résultat générique d'un appel : l'objet Java, le JSON brut, le modèle et la durée. */
    public record ReponseIa<T>(T resultat, String jsonBrut, String modele, long dureeMs) {
    }

    private final ChatClient chatClient;
    private final String modele;

    private final BeanOutputConverter<ResultatIaMedicament> convertisseurMedicament =
            new BeanOutputConverter<>(ResultatIaMedicament.class);
    private final BeanOutputConverter<ResultatSyntheseIa> convertisseurSynthese =
            new BeanOutputConverter<>(ResultatSyntheseIa.class);

    public IaService(ChatClient.Builder chatClientBuilder,
                     @Value("${medicascan.ia.modele}") String modele) {
        this.chatClient = chatClientBuilder.build();
        this.modele = modele;
    }

    /** Étape 5 : texte OCR d'un emballage vers fiche médicament. */
    public ReponseIa<ResultatIaMedicament> analyserTexteEmballage(String texteOcr) {
        ReponseIa<ResultatIaMedicament> r = appeler(INSTRUCTIONS_EMBALLAGE,
                "Texte OCR de l'emballage :\n\"\"\"\n" + texteOcr + "\n\"\"\"",
                convertisseurMedicament);
        return new ReponseIa<>(r.resultat().nettoyer(), r.jsonBrut(), r.modele(), r.dureeMs());
    }

    /** Étape 6 : anamnèse anonymisée vers synthèse structurée pour le médecin. */
    public ReponseIa<ResultatSyntheseIa> genererSynthese(String dossierAnonyme) {
        ReponseIa<ResultatSyntheseIa> r = appeler(INSTRUCTIONS_SYNTHESE,
                "Anamnèse saisie par le patient :\n\"\"\"\n" + dossierAnonyme + "\"\"\"",
                convertisseurSynthese);
        return new ReponseIa<>(r.resultat().nettoyer(), r.jsonBrut(), r.modele(), r.dureeMs());
    }

    /** Relit une synthèse stockée en JSON dans la base (pour l'afficher). */
    public ResultatSyntheseIa lireSynthese(String json) {
        if (json == null || json.isBlank()) {
            return new ResultatSyntheseIa(null, null, null, null, null, null, null, null, null).nettoyer();
        }
        return convertisseurSynthese.convert(json).nettoyer();
    }

    // ===================== Mécanique commune =====================

    /** Envoie un prompt au LLM local et convertit la réponse JSON dans le type T. */
    private <T> ReponseIa<T> appeler(String instructions, String message,
                                     BeanOutputConverter<T> convertisseur) {
        var options = OllamaChatOptions.builder()
                .model(modele)
                .temperature(0.0)
                .format("json");

        // Les accolades ont un sens spécial dans les modèles de prompt de Spring AI
        String messageSur = message.replace('{', '(').replace('}', ')');

        long debut = System.currentTimeMillis();
        try {
            String reponse = chatClient.prompt()
                    .system(instructions)
                    .user(messageSur)
                    .options(options)
                    .call()
                    .content();
            long duree = System.currentTimeMillis() - debut;

            String json = nettoyerJson(reponse);
            T resultat = convertisseur.convert(json);
            log.info("IA [{}] en {} ms", modele, duree);
            return new ReponseIa<>(resultat, json, modele, duree);

        } catch (RuntimeException e) {
            log.error("Échec de l'appel au LLM local", e);
            throw new ServiceIaIndisponibleException(
                    "L'IA locale ne répond pas : vérifiez qu'Ollama est lancé et que le modèle '"
                            + modele + "' est installé (ollama list)", e);
        }
    }

    /** Retire d'éventuelles balises `''json ... `'` autour de la réponse. */
    private String nettoyerJson(String reponse) {
        String t = reponse == null ? "" : reponse.trim();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```(json)?", "").replaceFirst("```$", "").trim();
        }
        return t;
    }
}