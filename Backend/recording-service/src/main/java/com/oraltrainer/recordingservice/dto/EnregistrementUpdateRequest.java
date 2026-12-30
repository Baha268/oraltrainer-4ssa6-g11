package com.oraltrainer.recordingservice.dto;

import com.oraltrainer.recordingservice.entity.StatutTraitement;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Modification d'un enregistrement.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record EnregistrementUpdateRequest(
        @NotNull Long userId,
        Long exerciseId,
        Long simulationId,
        Long etapeId,
        @PositiveOrZero Integer dureeSec,
        String format,
        StatutTraitement statut,
        String derniereErreur
) {}
