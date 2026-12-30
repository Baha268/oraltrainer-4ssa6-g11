package com.oraltrainer.contentservice.dto;

import com.oraltrainer.contentservice.entity.GrilleEvaluation;
import com.oraltrainer.contentservice.entity.NiveauCECRL;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Modification d'une certification.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record CertificationUpdateRequest(
        @NotBlank String code,
        @NotBlank String libelle,
        @NotBlank String langue,
        @NotNull NiveauCECRL niveauCible,
        @NotNull NiveauCECRL niveauMinimalAttestation,
        @Min(1) Integer nbEpreuvesRequises,
        GrilleEvaluation grille
) {}
