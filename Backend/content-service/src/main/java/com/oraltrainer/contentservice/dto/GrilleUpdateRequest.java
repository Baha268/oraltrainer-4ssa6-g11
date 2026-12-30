package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.CritereEvaluation;
import com.oraltrainer.contentservice.entity.NiveauCECRL;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Modification d'une grille d'évaluation.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record GrilleUpdateRequest(
        @NotBlank String nom,
        @NotNull NiveauCECRL niveau,
        List<@Valid CritereEvaluation> criteres
) {}
