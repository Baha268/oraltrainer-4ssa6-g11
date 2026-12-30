package com.oraltrainer.feedbackservice.clientfeign;

import com.oraltrainer.feedbackservice.dto.ExerciceDto;
import com.oraltrainer.feedbackservice.dto.GrilleEvaluationDto;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponses de secours lorsque content-service est arrêté ou que son circuit breaker est ouvert :
 * le feedback est alors calculé avec la grille par défaut.
 */
@Component
public class ContentClientFallback implements FallbackFactory<ContentClient> {

    @Override
    public ContentClient create(Throwable cause) {
        FallbackSupport.rethrowBusinessErrors(cause);
        return new ContentClient() {
            @Override
            public ExerciceDto getExerciseById(Long id) {
                FallbackSupport.logDegraded("content-service", cause);
                ExerciceDto dto = new ExerciceDto();
                dto.setId(id);
                dto.setTitre("Exercice n° " + id + " (détail momentanément indisponible)");
                dto.setIndisponible(true);
                return dto;
            }

            @Override
            public GrilleEvaluationDto getRubricById(Long id) {
                FallbackSupport.logDegraded("content-service", cause);
                GrilleEvaluationDto dto = new GrilleEvaluationDto();
                dto.setId(id);
                dto.setNom("Grille par défaut");
                dto.setIndisponible(true);
                return dto;
            }
        };
    }
}
