package com.oraltrainer.progressservice.dto;

import com.oraltrainer.progressservice.entity.TypeAlerte;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Modification d'une alerte.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record AlerteUpdateRequest(
        @NotNull TypeAlerte type,
        @NotBlank String message,
        Long formateurId,
        Boolean traitee
) {}
