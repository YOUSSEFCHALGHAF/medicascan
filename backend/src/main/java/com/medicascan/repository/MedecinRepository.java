package com.medicascan.repository;

import com.medicascan.entity.Medecin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedecinRepository extends JpaRepository<Medecin, Long> {

    Optional<Medecin> findByNumeroOrdre(String numeroOrdre);
    // Annuaire : les médecins actifs, par ordre alphabétique
    List<Medecin> findByActifTrueOrderByNomAsc();
}