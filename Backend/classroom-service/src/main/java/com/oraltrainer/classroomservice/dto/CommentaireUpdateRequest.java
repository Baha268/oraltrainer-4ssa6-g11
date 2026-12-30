package com.oraltrainer.classroomservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Modification d'un commentaire formateur.
 * Un champ facultatif absent (null) signifie « ne pas modifier » : il n'efface jamais la valeur enregistrée.
 */
public record CommentaireUpdateRequest(
        @NotBlank String contenu,
        Long feedbackId
) {}
