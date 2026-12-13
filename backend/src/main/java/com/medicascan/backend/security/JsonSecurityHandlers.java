package com.medicascan.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class JsonSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    /** 401 : personne n'est authentifié (pas de jeton, jeton invalide ou expiré). */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        ecrire(request, response, HttpStatus.UNAUTHORIZED,
                "Authentification requise : jeton absent, invalide ou expiré");
    }

    /** 403 : l'utilisateur est authentifié mais son rôle ne l'autorise pas. */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        ecrire(request, response, HttpStatus.FORBIDDEN,
                "Accès refusé : votre rôle ne permet pas cette action");
    }

    private void ecrire(HttpServletRequest request, HttpServletResponse response,
                        HttpStatus statut, String message) throws IOException {
        response.setStatus(statut.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String json = """
                {"statut":%d,"erreur":"%s","message":"%s","chemin":"%s","horodatage":"%s","details":{}}"""
                .formatted(statut.value(), statut.getReasonPhrase(), message,
                        request.getRequestURI(), LocalDateTime.now());
        response.getWriter().write(json);
    }
}