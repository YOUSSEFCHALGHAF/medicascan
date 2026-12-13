package com.medicascan.backend.dto;


import com.medicascan.backend.entity.Allergie;
import com.medicascan.backend.entity.enums.Severite;

public record AllergieDto(Long id, String substance, Severite severite) {

    public static AllergieDto depuis(Allergie a) {
        return new AllergieDto(a.getId(), a.getSubstance(), a.getSeverite());
    }
}