package com.medicascan.controller;

import com.medicascan.dto.scan.ConfirmationScanRequest;
import com.medicascan.dto.scan.ScanResponse;
import com.medicascan.dto.scan.ScanResumeDto;
import com.medicascan.security.UtilisateurPrincipal;
import com.medicascan.service.ScanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Réservé au rôle PATIENT (voir SecurityConfig). */
@RestController
@RequestMapping("/api/scans")
@RequiredArgsConstructor
public class ScanController {

    private final ScanService scanService;

    /** POST /api/scans : envoyer une photo (form-data, champ "image"). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ScanResponse scanner(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                @RequestPart("image") MultipartFile image) {
        return scanService.analyser(moi.getId(), image);
    }

    /** GET /api/scans : historique de mes scans. */
    @GetMapping
    public List<ScanResumeDto> historique(@AuthenticationPrincipal UtilisateurPrincipal moi) {
        return scanService.historique(moi.getId());
    }

    /** PUT /api/scans/{id}/confirmation : valider un scan (corps facultatif : posologie). */
    @PutMapping("/{id}/confirmation")
    public ScanResumeDto confirmer(@AuthenticationPrincipal UtilisateurPrincipal moi,
                                   @PathVariable("id") Long id,
                                   @Valid @RequestBody(required = false) ConfirmationScanRequest requete) {
        return scanService.confirmer(moi.getId(), id, requete);
    }
}