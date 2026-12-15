package com.medicascan.config;


import com.medicascan.security.JsonSecurityHandlers;
import com.medicascan.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;
    private final JsonSecurityHandlers jsonSecurityHandlers;

    /** Hachage des mots de passe. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Vérifie e-mail + mot de passe lors de la connexion (utilisé par AuthService). */
    @Bean
    public AuthenticationManager authenticationManager(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider fournisseur = new DaoAuthenticationProvider(userDetailsService);
        fournisseur.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(fournisseur);
    }

    /** Les règles d'accès de toute l'API. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API REST sans cookie de session : la protection CSRF est inutile
                .csrf(csrf -> csrf.disable())

                // Aucune session côté serveur : chaque requête porte son jeton
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // Routes publiques
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Routes réservées par rôle
                        .requestMatchers("/api/admin/**", "/api/test/**").hasRole("ADMIN")
                        .requestMatchers("/api/medecin/**", "/api/syntheses/**").hasRole("MEDECIN")
                        .requestMatchers("/api/patients/**", "/api/scans/**",
                                "/api/anamneses/**", "/api/annuaire/**").hasRole("PATIENT")
                        // Tout le reste : il suffit d'être connecté (ex. GET /api/auth/me).
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/test/**").permitAll()   // ← ajouter cette ligne
                        .requestMatchers("/api/patients/**").hasRole("PATIENT")
                        .requestMatchers("/api/scans/**").hasRole("PATIENT")      // NOUVEAU
                        // Tout le reste : il suffit d'être connecté (ex. GET /api/auth/me)
                        .anyRequest().authenticated())

                // Réponses JSON pour les 401 et 403
                .exceptionHandling(erreurs -> erreurs
                        .authenticationEntryPoint(jsonSecurityHandlers)
                        .accessDeniedHandler(jsonSecurityHandlers))

                // Notre filtre JWT passe avant le filtre de connexion standard de Spring
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}