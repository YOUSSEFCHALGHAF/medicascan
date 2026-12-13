package com.medicascan.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    /** Encodeur utilisé pour hacher les mots de passe (BCrypt). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * TEMPORAIRE (étape 3) : toutes les requêtes sont autorisées pour pouvoir tester.
     * Remplacé à l'étape 4 par l'authentification JWT et les rôles.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())   // API REST sans session ni formulaire
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}