package com.oraltrainer.classroomservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Modification d'un établissement.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record EtablissementUpdateRequest(
        @NotBlank String nom,
        String adresse,
        String ville
) {}
