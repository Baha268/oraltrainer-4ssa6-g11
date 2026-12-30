package com.oraltrainer.progressservice.dto;

import com.oraltrainer.progressservice.entity.Competence;
import com.oraltrainer.progressservice.entity.NiveauCECRL;
import com.oraltrainer.progressservice.entity.StatutObjectif;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * Modification d'un objectif.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record ObjectifUpdateRequest(
        @NotNull NiveauCECRL niveauCible,
        @NotNull Competence competence,
        LocalDate echeance,
        @DecimalMin("0") @DecimalMax("100") Double pourcentageAtteint,
        StatutObjectif statut
) {}
