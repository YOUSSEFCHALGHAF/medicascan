package com.medicascan.service;

import com.medicascan.exception.RegleMetierException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class StockageImageService {

    private static final Set<String> TYPES_ACCEPTES = Set.of("image/jpeg", "image/png");

    private final Path dossier;

    public StockageImageService(@Value("${medicascan.upload.dossier}") String dossier) throws IOException {
        this.dossier = Paths.get(dossier).toAbsolutePath().normalize();
        Files.createDirectories(this.dossier);   // crée uploads/scans s'il n'existe pas
        log.info("Images des scans stockées dans {}", this.dossier);
    }

    /** Enregistre l'image sous un nom aléatoire et renvoie son chemin. */
    public Path enregistrer(MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new RegleMetierException("Aucune image reçue (champ 'image')");
        }
        String type = fichier.getContentType();
        if (type == null || !TYPES_ACCEPTES.contains(type.toLowerCase())) {
            throw new RegleMetierException("Format non accepté : envoyez une image JPEG ou PNG");
        }

        String extension = type.toLowerCase().endsWith("png") ? ".png" : ".jpg";
        Path destination = dossier.resolve(UUID.randomUUID() + extension);

        try (InputStream entree = fichier.getInputStream()) {
            Files.copy(entree, destination);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible d'enregistrer l'image", e);
        }
        return destination;
    }
}