package com.medicascan.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey cle;

    @Getter
    private final long dureeValiditeMs;

    /** Les valeurs viennent d'application –local).properties. */
    public JwtService(@Value("${medicascan.jwt.secret}") String secretBase64,
                      @Value("${medicascan.jwt.expiration-ms}") long dureeValiditeMs) {
        // Clé HMAC-SHA construite à partir des 64 octets aléatoires générés en 4.1
        this.cle = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretBase64));
        this.dureeValiditeMs = dureeValiditeMs;
    }

    /** Crée un jeton signé contenant l'e-mail, l'id et le rôle. */
    public String genererToken(UtilisateurPrincipal utilisateur) {
        Date maintenant = new Date();
        return Jwts.builder()
                .subject(utilisateur.getUsername())               // "sub" : l'e-mail
                .claim("id", utilisateur.getId())
                .claim("role", utilisateur.getRole().name())
                .issuedAt(maintenant)                             // "iat" : date de création
                .expiration(new Date(maintenant.getTime() + dureeValiditeMs))  // "exp"
                .signWith(cle)                                    // signature HMAC
                .compact();
    }

    /** Lit l'e-mail. Lᵉve une JwtException si le jeton est falsifié ou expiré. */
    public String extraireEmail(String token) {
        return lireClaims(token).getSubject();
    }

    /** Le jeton appartient-il à cet utilisateur et n'est-il pas expiré ? */
    public boolean estValide(String token, UserDetails utilisateur) {
        Claims claims = lireClaims(token);
        return claims.getSubject().equals(utilisateur.getUsername())
                && claims.getExpiration().after(new Date());
    }

    private Claims lireClaims(String token) {
        return Jwts.parser()
                .verifyWith(cle)              // vérifie la signature
                .build()
                .parseSignedClaims(token)     // vérifie aussi l'expiration
                .getPayload();
    }
}