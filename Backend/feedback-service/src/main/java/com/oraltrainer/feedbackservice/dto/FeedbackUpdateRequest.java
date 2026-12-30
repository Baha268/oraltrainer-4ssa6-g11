package com.oraltrainer.feedbackservice.dto;

import com.oraltrainer.feedbackservice.entity.Correction;
import com.oraltrainer.feedbackservice.entity.NiveauCECRL;
import com.oraltrainer.feedbackservice.entity.Recommandation;
import com.oraltrainer.feedbackservice.entity.ScoreCritere;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Modification d'un feedback.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record FeedbackUpdateRequest(
        @NotNull Long userId,
        @NotNull Long recordingId,
        Long exerciseId,
        Long simulationId,
        @DecimalMin("0") @DecimalMax("20") Double scoreGlobal,
        NiveauCECRL niveauEstime,
        List<@Valid ScoreCritere> scoresCriteres,
        List<@Valid Correction> corrections,
        List<@Valid Recommandation> recommandations
) {}
