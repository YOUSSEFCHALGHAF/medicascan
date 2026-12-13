package com.medicascan.backend.security;


import com.medicascan.backend.entity.Utilisateur;
import com.medicascan.backend.entity.enums.Role;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class UtilisateurPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String motDePasse;
    private final Role role;
    private final boolean actif;

    public UtilisateurPrincipal(Utilisateur u) {
        this.id = u.getId();
        this.email = u.getEmail();
        this.motDePasse = u.getMotDePasse();
        this.role = u.getRole();
        this.actif = u.isActif();
    }

    /** Spring Security attend le préfixe ROLE_ : PATIENT devient ROLE_PATIENT. */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return motDePasse;
    }

    /** L'identifiant de connexion est l'e-mail. */
    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /** Un compte désactivé par l'admin ne peut plus se connecter. */
    @Override
    public boolean isEnabled() {
        return actif;
    }
}