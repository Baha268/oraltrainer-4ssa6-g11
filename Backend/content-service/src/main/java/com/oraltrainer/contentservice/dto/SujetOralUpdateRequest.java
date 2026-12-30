package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.Certification;
import com.oraltrainer.contentservice.entity.StatutPublication;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Modification d'un sujet oral.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record SujetOralUpdateRequest(
        @NotBlank String titre,
        String theme,
        String consigne,
        @Min(0) Integer dureePreparationSec,
        StatutPublication statut,
        Certification certification
) {}
