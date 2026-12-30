package com.oraltrainer.classroomservice.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * Modification d'un parcours assigné.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record ParcoursUpdateRequest(
        @NotNull Long certificationId,
        List<Long> subjectIds,
        LocalDate dateLimite
) {}
