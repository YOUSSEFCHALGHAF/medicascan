package com.medicascan.backend.repository;

import com.medicascan.backend.entity.Medicament;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicamentRepository extends JpaRepository<Medicament, Long> {

    // Recherche libre : le texte apparaît dans le nom OU dans la DCI (10 résultats max)
    List<Medicament> findTop10ByNomCommercialContainingIgnoreCaseOrDciContainingIgnoreCase(
            String nom, String dci);

    // Recherche par code-barres (V2)
    Optional<Medicament> findByCodeBarre(String codeBarre);

    // Exemple de requête JPQL écrite à la main : nom exact, sans tenir compte des majuscules.
    // Elle servira à retrouver le médicament renvoyé par l'IA (étape 5).
    @Query("SELECT m FROM Medicament m WHERE LOWER(m.nomCommercial) = LOWER(:nom)")
    List<Medicament> trouverParNomExact(@Param("nom") String nom);
}