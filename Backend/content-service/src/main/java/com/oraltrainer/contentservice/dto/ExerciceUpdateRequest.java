package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.GrilleEvaluation;
import com.oraltrainer.contentservice.entity.NiveauCECRL;
import com.oraltrainer.contentservice.entity.StatutPublication;
import com.oraltrainer.contentservice.entity.SujetOral;
import com.oraltrainer.contentservice.entity.TypeExercice;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Modification d'un exercice.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record ExerciceUpdateRequest(
        @NotBlank String titre,
        String consigne,
        @NotNull TypeExercice type,
        @NotNull NiveauCECRL niveau,
        List<String> tags,
        StatutPublication statut,
        SujetOral sujet,
        GrilleEvaluation grille
) {}
