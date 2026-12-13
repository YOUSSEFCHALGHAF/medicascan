package com.medicascan.backend.repository;

import com.medicascan.backend.entity.SyntheseIA;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SyntheseIARepository extends JpaRepository<SyntheseIA, Long> {

    Optional<SyntheseIA> findByAnamneseId(Long anamneseId);
}