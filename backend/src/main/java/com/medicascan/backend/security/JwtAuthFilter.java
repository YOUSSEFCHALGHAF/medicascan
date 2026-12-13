package com.medicascan.backend.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIXE = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chaine) throws ServletException, IOException {

        String entete = request.getHeader(HttpHeaders.AUTHORIZATION);

        // 1. Pas de jeton : on laisse passer. Si la route est protégée, Spring renverra 401.
        if (entete == null || !entete.startsWith(PREFIXE)) {
            chaine.doFilter(request, response);
            return;
        }

        String token = entete.substring(PREFIXE.length());
        try {
            String email = jwtService.extraireEmail(token);

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails utilisateur = userDetailsService.loadUserByUsername(email);

                // 2. Jeton valide + compte actif : l'utilisateur est authentifié pour CETTE requête
                if (jwtService.estValide(token, utilisateur) && utilisateur.isEnabled()) {
                    UsernamePasswordAuthenticationToken authentification =
                            new UsernamePasswordAuthenticationToken(
                                    utilisateur, null, utilisateur.getAuthorities());
                    authentification.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentification);
                }
            }
        } catch (JwtException | UsernameNotFoundException e) {
            // 3. Jeton falsifié, expiré ou compte supprimé : pas d'authentification
            logger.debug("Jeton JWT refusé : " + e.getMessage());
        }

        chaine.doFilter(request, response);
    }
}