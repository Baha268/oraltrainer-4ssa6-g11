package com.oraltrainer.contentservice.dto;

/**
 * Réponse de simulation-service : nombre d'examens blancs qui utilisent un sujet.
 */
public record UtilisationSujetDto(Long subjectId, long nbExamens) {}
