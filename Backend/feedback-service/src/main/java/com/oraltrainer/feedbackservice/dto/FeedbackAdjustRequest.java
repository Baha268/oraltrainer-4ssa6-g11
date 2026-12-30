package com.oraltrainer.feedbackservice.dto;

import com.oraltrainer.feedbackservice.entity.NiveauCECRL;
import com.oraltrainer.feedbackservice.entity.ScoreCritere;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import java.util.List;

/**
 * Ajustement des notes par le formateur.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record FeedbackAdjustRequest(
        @DecimalMin("0") @DecimalMax("20") Double scoreGlobal,
        NiveauCECRL niveauEstime,
        List<@Valid ScoreCritere> scoresCriteres
) {}
