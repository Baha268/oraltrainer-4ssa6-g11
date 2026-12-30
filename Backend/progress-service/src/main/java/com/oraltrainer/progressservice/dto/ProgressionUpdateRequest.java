package com.oraltrainer.progressservice.dto;

import com.oraltrainer.progressservice.entity.NiveauCECRL;
import com.oraltrainer.progressservice.entity.Tendance;
import java.time.LocalDateTime;

/**
 * Modification manuelle d'une progression.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record ProgressionUpdateRequest(
        NiveauCECRL niveauActuel,
        Tendance tendance,
        LocalDateTime derniereActivite
) {}
