package com.oraltrainer.simulationservice.dto;

/**
 * Nombre d'examens blancs qui utilisent un sujet, demandé par content-service avant une suppression.
 */
public record UtilisationSujetDto(Long subjectId, long nbExamens) {}
