package com.oraltrainer.classroomservice.dto;

import com.oraltrainer.classroomservice.entity.Etablissement;
import com.oraltrainer.classroomservice.entity.NiveauCECRL;
import com.oraltrainer.classroomservice.entity.StatutClasse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Modification d'une classe.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record ClasseUpdateRequest(
        @NotBlank String nom,
        @NotNull NiveauCECRL niveau,
        String anneeScolaire,
        @NotNull Long formateurId,
        StatutClasse statut,
        Etablissement etablissement
) {}
