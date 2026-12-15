package com.medicascan.dto.patient;


import com.medicascan.entity.Allergie;
import com.medicascan.entity.enums.Severite;

public record AllergieDto(Long id, String substance, Severite severite) {

    public static AllergieDto depuis(Allergie a) {
        return new AllergieDto(a.getId(), a.getSubstance(), a.getSeverite());
    }
}