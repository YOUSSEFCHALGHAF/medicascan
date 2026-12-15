package com.medicascan.service;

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

    /** Le "rôle" donné au modèle : c'est le prompt engineering du projet. */
    private static final String INSTRUCTIONS = """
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

    /** Résultat d'un appel : l'objet Java, le JSON brut (stocké en base), le modèle et la durée. */
    public record ReponseIa(ResultatIaMedicament resultat, String jsonBrut, String modele, long dureeMs) {
    }

    private final ChatClient chatClient;
    private final String modele;

    // Génère le schéma JSON à partir du record, et reconvertit la réponse en objet Java
    private final BeanOutputConverter<ResultatIaMedicament> convertisseur =
            new BeanOutputConverter<>(ResultatIaMedicament.class);

    public IaService(ChatClient.Builder chatClientBuilder,
                     @Value("${medicascan.ia.modele}") String modele) {
        this.chatClient = chatClientBuilder.build();
        this.modele = modele;
    }

    public ReponseIa analyserTexteEmballage(String texteOcr) {
        OllamaChatOptions options = OllamaChatOptions.builder()
                .model(modele)
                .temperature(0.0)                               // réponses stables
                .outputSchema(convertisseur.getJsonSchema())    // JSON imposé
                .build();

        // Les accolades { } ont un sens spécial dans les modèles de prompt de Spring AI :
        // on les remplace pour qu'un texte OCR qui en contient ne provoque pas d'erreur.
        String texteSur = texteOcr.replace('{', '(').replace('}', ')');

        long debut = System.currentTimeMillis();
        try {
            String reponse = chatClient.prompt()
                    .system(INSTRUCTIONS)
                    .user("Texte OCR de l'emballage :\n\"\"\"\n" + texteSur + "\n\"\"\"")
                    .call()
                    .content();
            long duree = System.currentTimeMillis() - debut;

            String json = nettoyerJson(reponse);
            ResultatIaMedicament resultat = convertisseur.convert(json).nettoyer();
            log.info("IA [{}] en {} ms : {}", modele, duree, resultat);
            return new ReponseIa(resultat, json, modele, duree);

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