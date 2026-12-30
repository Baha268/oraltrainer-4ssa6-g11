package com.oraltrainer.simulationservice.dto;

import com.oraltrainer.simulationservice.entity.StatutSimulation;
import jakarta.validation.constraints.NotNull;

/**
 * Modification d'une simulation.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record SimulationUpdateRequest(
        @NotNull Long userId,
        @NotNull Long certificationId,
        @NotNull Long subjectId,
        StatutSimulation statut
) {}
