package com.medicascan.exception;
import com.medicascan.exception.ServiceIaIndisponibleException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import com.medicascan.dto.ErreurResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice   // intercepte les exceptions de TOUS les contrôleurs
@Slf4j
public class GlobalExceptionHandler {

    // ---------- 400 : données invalides ----------

    /** Échec des annotations @NotBlank, @Email, @Pattern... sur un DTO annoté @Valid. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurResponse> validation(MethodArgumentNotValidException ex,
                                                     HttpServletRequest req) {
        Map<String, String> details = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> details.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return reponse(HttpStatus.BAD_REQUEST, "Certaines données sont invalides", req, details);
    }

    /** JSON mal formé ou valeur d'enum inconnue (ex. "severite": "TRES_GRAVE"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurResponse> jsonIllisible(HttpMessageNotReadableException ex,
                                                        HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, "Corps de requête JSON illisible ou mal formé", req, Map.of());
    }

    /** Paramètre d'URL du mauvais type (ex. /dossier/abc au lieu d'un nombre). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErreurResponse> mauvaisType(MethodArgumentTypeMismatchException ex,
                                                      HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST,
                "Valeur invalide pour le paramètre '" + ex.getName() + "'", req, Map.of());
    }

    @ExceptionHandler(RegleMetierException.class)
    public ResponseEntity<ErreurResponse> regleMetier(RegleMetierException ex, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage(), req, Map.of());
    }

    /** Règles codées dans les entités (ex. confirmer un scan non reconnu). */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErreurResponse> etatInvalide(IllegalStateException ex, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage(), req, Map.of());
    }

    // ---------- 401 / 403 : sécurité ----------

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErreurResponse> mauvaisIdentifiants(BadCredentialsException ex,
                                                              HttpServletRequest req) {
        // Message volontairement vague : on ne dit pas si c'est l'e-mail ou le mot de passe
        return reponse(HttpStatus.UNAUTHORIZED, "E-mail ou mot de passe incorrect", req, Map.of());
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErreurResponse> compteDesactive(DisabledException ex, HttpServletRequest req) {
        return reponse(HttpStatus.FORBIDDEN, "Ce compte est désactivé. Contactez l'administrateur.", req, Map.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErreurResponse> nonAuthentifie(AuthenticationException ex, HttpServletRequest req) {
        return reponse(HttpStatus.UNAUTHORIZED, "Authentification requise", req, Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErreurResponse> accesRefuse(AccessDeniedException ex, HttpServletRequest req) {
        return reponse(HttpStatus.FORBIDDEN, ex.getMessage(), req, Map.of());
    }

    // ---------- 404 / 409 ----------

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErreurResponse> introuvable(RessourceIntrouvableException ex,
                                                      HttpServletRequest req) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage(), req, Map.of());
    }

    /** URL qui ne correspond à aucun endpoint. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErreurResponse> urlInconnue(NoResourceFoundException ex, HttpServletRequest req) {
        return reponse(HttpStatus.NOT_FOUND, "Aucun endpoint à cette adresse", req, Map.of());
    }

    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<ErreurResponse> conflit(ConflitException ex, HttpServletRequest req) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage(), req, Map.of());
    }
    // ---------- Envoi de fichiers et IA ----------

    /** Le champ "image" est absent de la requête form-data. */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErreurResponse> fichierManquant(MissingServletRequestPartException ex,
                                                          HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST,
                "Le fichier '" + ex.getRequestPartName() + "' est manquant (form-data)", req, Map.of());
    }

    /** Image plus lourde que spring.servlet.multipart.max-file-size (10 Mo). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErreurResponse> fichierTropLourd(MaxUploadSizeExceededException ex,
                                                           HttpServletRequest req) {
        return reponse(HttpStatus.valueOf(413), "Image trop lourde : 10 Mo maximum", req, Map.of());
    }

    /** OCR ou LLM local indisponible. */
    @ExceptionHandler(ServiceIaIndisponibleException.class)
    public ResponseEntity<ErreurResponse> iaIndisponible(ServiceIaIndisponibleException ex,
                                                         HttpServletRequest req) {
        return reponse(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), req, Map.of());
    }
    // ---------- 500 : tout le reste ----------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErreurResponse> erreurInattendue(Exception ex, HttpServletRequest req) {
        log.error("Erreur inattendue sur {}", req.getRequestURI(), ex);   // trace complète dans la console
        // Le client ne reçoit jamais le détail technique (sécurité).
        return reponse(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne du serveur", req, Map.of());
    }

    // ---------- Méthode commune ----------

    private ResponseEntity<ErreurResponse> reponse(HttpStatus statut, String message,
                                                   HttpServletRequest req, Map<String, String> details) {
        ErreurResponse corps = new ErreurResponse(
                statut.value(),
                statut.getReasonPhrase(),
                message,
                req.getRequestURI(),
                LocalDateTime.now(),
                details);
        return ResponseEntity.status(statut).body(corps);
    }
}