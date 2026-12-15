package com.medicascan.service;

import com.medicascan.exception.RegleMetierException;
import com.medicascan.exception.ServiceIaIndisponibleException;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@Slf4j
public class OcrService {

    // Tesseract lit mieux des lettres assez grandes ; au-delà de 2500 px, c'est juste plus lent
    private static final int LARGEUR_MIN = 1200;
    private static final int LARGEUR_MAX = 2500;

    private final String dossierTessdata;
    private final String langues;
    private final int modeSegmentation;

    public OcrService(@Value("${medicascan.ocr.tessdata}") String dossierTessdata,
                      @Value("${medicascan.ocr.langues:fra+eng}") String langues,
                      @Value("${medicascan.ocr.psm:11}") int modeSegmentation) {
        this.dossierTessdata = dossierTessdata;
        this.langues = langues;
        this.modeSegmentation = modeSegmentation;

        // Vérification dès le démarrage : message clair si le chemin est faux
        if (!Files.isDirectory(Paths.get(dossierTessdata))) {
            log.warn("Dossier tessdata introuvable : {} (vérifiez medicascan.ocr.tessdata)", dossierTessdata);
        }
    }

    /** Lit le texte d'une image. Renvoie une chaîne vide si rien n'est lisible. */
    public String extraireTexte(Path cheminImage) {
        BufferedImage image;
        try {
            image = ImageIO.read(cheminImage.toFile());
        } catch (IOException e) {
            throw new RegleMetierException("Image illisible ou corrompue");
        }
        if (image == null) {
            throw new RegleMetierException("Format d'image non pris en charge (utilisez JPEG ou PNG)");
        }

        // Un objet Tesseract n'est pas partageable entre requêtes : on en crée un par appel
        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(dossierTessdata);
        tesseract.setLanguage(langues);
        tesseract.setPageSegMode(modeSegmentation);   // 11 = texte éparpillé (emballages)
        tesseract.setOcrEngineMode(1);                // 1 = moteur LSTM (réseau de neurones)

        try {
            String texte = tesseract.doOCR(preparer(image));
            return texte == null ? "" : texte.trim();
        } catch (TesseractException | Error e) {
            // Error : capture aussi les erreurs de chargement de la bibliothèque native
            log.error("Échec de l'OCR", e);
            throw new ServiceIaIndisponibleException(
                    "La lecture du texte (OCR) a échoué : vérifiez l'installation de Tesseract", e);
        }
    }

    /** Prétraitement : redimensionnement + niveaux de gris. */
    BufferedImage preparer(BufferedImage source) {
        double facteur = 1.0;
        if (source.getWidth() < LARGEUR_MIN) {
            facteur = (double) LARGEUR_MIN / source.getWidth();
        } else if (source.getWidth() > LARGEUR_MAX) {
            facteur = (double) LARGEUR_MAX / source.getWidth();
        }
        int largeur = (int) Math.round(source.getWidth() * facteur);
        int hauteur = (int) Math.round(source.getHeight() * facteur);

        BufferedImage gris = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gris.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source, 0, 0, largeur, hauteur, null);
        g.dispose();
        return gris;
    }
}